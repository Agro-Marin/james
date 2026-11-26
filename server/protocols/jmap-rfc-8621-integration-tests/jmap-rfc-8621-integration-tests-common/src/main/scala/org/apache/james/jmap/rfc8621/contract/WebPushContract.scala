/****************************************************************
 * Licensed to the Apache Software Foundation (ASF) under one   *
 * or more contributor license agreements.  See the NOTICE file *
 * distributed with this work for additional information        *
 * regarding copyright ownership.  The ASF licenses this file   *
 * to you under the Apache License, Version 2.0 (the            *
 * "License"); you may not use this file except in compliance   *
 * with the License.  You may obtain a copy of the License at   *
 *                                                              *
 *   http://www.apache.org/licenses/LICENSE-2.0                 *
 *                                                              *
 * Unless required by applicable law or agreed to in writing,   *
 * software distributed under the License is distributed on an  *
 * "AS IS" BASIS, WITHOUT WARRANTIES OR CONDITIONS OF ANY       *
 * KIND, either express or implied.  See the License for the    *
 * specific language governing permissions and limitations      *
 * under the License.                                           *
 ****************************************************************/

package org.apache.james.jmap.rfc8621.contract

import java.nio.charset.StandardCharsets
import java.security.KeyPair
import java.security.interfaces.{ECPrivateKey, ECPublicKey}
import java.time.temporal.ChronoUnit
import java.util.Base64
import java.util.UUID
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicReference
import java.util.function.Consumer

import com.google.common.hash.Hashing
import com.google.crypto.tink.apps.webpush.WebPushHybridDecrypt
import com.google.crypto.tink.subtle.EllipticCurves
import com.google.crypto.tink.subtle.EllipticCurves.CurveType
import io.netty.handler.codec.http.HttpHeaderNames.ACCEPT
import io.restassured.RestAssured.{`given`, requestSpecification}
import io.restassured.http.ContentType.JSON
import net.javacrumbs.jsonunit.assertj.JsonAssertions.assertThatJson
import org.apache.http.HttpStatus
import org.apache.http.HttpStatus.SC_OK
import org.apache.james.GuiceJamesServer
import org.apache.james.core.Username
import org.apache.james.jmap.core.ResponseObject.SESSION_STATE
import org.apache.james.jmap.http.UserCredential
import org.apache.james.jmap.rfc8621.contract.Fixture.{ACCEPT_RFC8621_VERSION_HEADER, ANDRE_PASSWORD, BOB_PASSWORD, DOMAIN, authScheme, baseRequestSpecBuilder, identityIdOf}
import org.apache.james.jmap.rfc8621.contract.tags.CategoryTags
import org.apache.james.mailbox.DefaultMailboxes
import org.apache.james.mailbox.MessageManager.AppendCommand
import org.apache.james.mailbox.model.{MailboxConstants, MailboxPath, MessageId}
import org.apache.james.mime4j.dom.Message
import org.apache.james.modules.MailboxProbeImpl
import org.apache.james.modules.protocols.SmtpGuiceProbe
import org.apache.james.utils.{DataProbeImpl, SMTPMessageSender, SpoolerProbe, UpdatableTickingClock}
import org.assertj.core.api.Assertions.assertThat
import org.awaitility.Awaitility
import org.awaitility.Durations.ONE_HUNDRED_MILLISECONDS
import org.awaitility.core.ConditionFactory
import org.junit.jupiter.api.{BeforeEach, Tag, Test}
import org.mockserver.integration.ClientAndServer
import org.mockserver.mock.action.ExpectationResponseCallback
import org.mockserver.model.HttpRequest.request
import org.mockserver.model.HttpResponse.response
import org.mockserver.model.JsonBody.json
import org.mockserver.model.Not.not
import org.mockserver.model.{HttpRequest, HttpResponse}
import org.mockserver.verify.VerificationTimes
import play.api.libs.json.{JsObject, JsString, Json}

import scala.jdk.CollectionConverters._

object WebPushContractContext {
  case class TestContext(bobUsername: Username, bobAccountId: String, andreUsername: Username)
  val currentContext: java.util.concurrent.atomic.AtomicReference[TestContext] = new java.util.concurrent.atomic.AtomicReference[TestContext]()
}

trait WebPushContract {
  import WebPushContractContext.currentContext

  def bobUsername: Username = currentContext.get().bobUsername
  def bobAccountId: String = currentContext.get().bobAccountId
  def andreUsername: Username = currentContext.get().andreUsername

  private lazy val awaitAtMostTenSeconds: ConditionFactory = Awaitility.`with`
    .pollInterval(ONE_HUNDRED_MILLISECONDS)
    .and.`with`.pollDelay(ONE_HUNDRED_MILLISECONDS)
    .await
    .atMost(10, TimeUnit.SECONDS)
  private lazy val PUSH_URL_PATH: String = "/push2"

  @BeforeEach
  def setUp(server: GuiceJamesServer): Unit = {
    val uniqueSuffix = UUID.randomUUID().toString.replace("-", "").take(8)
    val bob = Username.fromLocalPartWithDomain(s"bob$uniqueSuffix", DOMAIN)
    val andre = Username.fromLocalPartWithDomain(s"andre$uniqueSuffix", DOMAIN)
    currentContext.set(WebPushContractContext.TestContext(
      bob, Hashing.sha256().hashString(bob.asString(), StandardCharsets.UTF_8).toString, andre))
    server.getProbe(classOf[DataProbeImpl])
      .fluent()
      .addDomain(DOMAIN.asString())
      .addUser(bobUsername.asString(), BOB_PASSWORD)
      .addUser(andreUsername.asString(), ANDRE_PASSWORD)

    server.getProbe(classOf[MailboxProbeImpl])
      .createMailbox(MailboxPath.inbox(bobUsername))

    requestSpecification = baseRequestSpecBuilder(server)
      .setAuth(authScheme(UserCredential(bobUsername, BOB_PASSWORD)))
      .addHeader(ACCEPT.toString, ACCEPT_RFC8621_VERSION_HEADER)
      .build()
  }

  private def getPushServerUrl(pushServer: ClientAndServer): String =
    s"http://127.0.0.1:${pushServer.getLocalPort}$PUSH_URL_PATH"

  private def createPushSubscription(pushServer: ClientAndServer): String =
    `given`
      .body(
        s"""{
           |    "using": ["urn:ietf:params:jmap:core"],
           |    "methodCalls": [
           |      [
           |        "PushSubscription/set",
           |        {
           |            "create": {
           |                "4f29": {
           |                  "deviceClientId": "a889-ffea-910",
           |                  "url": "${getPushServerUrl(pushServer)}",
           |                  "types": ["Mailbox"]
           |                }
           |              }
           |        },
           |        "c1"
           |      ]
           |    ]
           |  }""".stripMargin)
    .when
      .post
    .`then`
      .statusCode(SC_OK)
      .extract()
      .jsonPath()
      .get("methodResponses[0][1].created.4f29.id")

  private def updateValidateVerificationCode(pushSubscriptionId: String, verificationCode: String): String =
    `given`()
      .body(
        s"""{
           |    "using": ["urn:ietf:params:jmap:core"],
           |    "methodCalls": [
           |      [
           |        "PushSubscription/set",
           |        {
           |            "update": {
           |                "$pushSubscriptionId": {
           |                  "verificationCode": "$verificationCode"
           |                }
           |              }
           |        },
           |        "c1"
           |      ]
           |    ]
           |  }""".stripMargin)
    .when
      .post
    .`then`
      .statusCode(SC_OK)
      .contentType(JSON)
      .extract()
      .body()
      .asString()

  private def sendEmailToBob(server: GuiceJamesServer): Unit = {
    val smtpMessageSender: SMTPMessageSender = new SMTPMessageSender(DOMAIN.asString())
    smtpMessageSender.connect("127.0.0.1", server.getProbe(classOf[SmtpGuiceProbe]).getSmtpPort)
      .authenticate(andreUsername.asString, ANDRE_PASSWORD)
      .sendMessage(andreUsername.asString, bobUsername.asString())
    smtpMessageSender.close()

    awaitAtMostTenSeconds.until(() => server.getProbe(classOf[SpoolerProbe]).processingFinished())
  }

  private def setupPushServerCallback(pushServer: ClientAndServer): AtomicReference[String] = {
    val bodyRequestOnPushServer: AtomicReference[String] = new AtomicReference("")
    pushServer
      .when(request
        .withPath(PUSH_URL_PATH)
        .withMethod("POST"))
      .respond(new ExpectationResponseCallback() {
        override def handle(httpRequest: HttpRequest): HttpResponse = {
          bodyRequestOnPushServer.set(httpRequest.getBodyAsString)
          response()
            .withStatusCode(HttpStatus.SC_CREATED)
        }
      })
    bodyRequestOnPushServer
  }

  @Test
  @Tag(CategoryTags.BASIC_FEATURE)
  def correctBehaviourShouldSuccess(server: GuiceJamesServer, pushServer: ClientAndServer): Unit = {
    val bodyRequestOnPushServer: AtomicReference[String] = setupPushServerCallback(pushServer)

    val pushSubscriptionId: String = createPushSubscription(pushServer)
    awaitAtMostTenSeconds.untilAsserted { () =>
      val bodyAssert: Consumer[HttpRequest] = request => assertThatJson(request.getBodyAsString)
        .isEqualTo(
          s"""{
             |    "@type": "PushVerification",
             |    "pushSubscriptionId": "$pushSubscriptionId",
             |    "verificationCode": "$${json-unit.any-string}"
             |}""".stripMargin)

      assertThat(pushServer.retrieveRecordedRequests(HttpRequest.request().withPath(PUSH_URL_PATH)).toSeq.asJava)
        .hasSizeGreaterThanOrEqualTo(1)
        .anySatisfy(bodyAssert)
    }

    val verificationCode: String = Json.parse(bodyRequestOnPushServer.get()).asInstanceOf[JsObject]
      .value("verificationCode")
      .asInstanceOf[JsString]
      .value

    val updateVerificationCodeResponse: String = updateValidateVerificationCode(pushSubscriptionId, verificationCode)

    assertThatJson(updateVerificationCodeResponse)
      .isEqualTo(
        s"""{
           |    "sessionState": "${SESSION_STATE.value}",
           |    "methodResponses": [
           |        [
           |            "PushSubscription/set",
           |            {
           |                "updated": {
           |                    "$pushSubscriptionId": {}
           |                }
           |            },
           |            "c1"
           |        ]
           |    ]
           |}""".stripMargin)

    sendEmailToBob(server)

    awaitAtMostTenSeconds.untilAsserted { () =>
      val bodyAssert: Consumer[HttpRequest] = request => assertThatJson(request.getBodyAsString)
        .isEqualTo(
          s"""{
             |    "@type": "StateChange",
             |    "changed": {
             |        "$bobAccountId": {
             |          "Mailbox": "$${json-unit.any-string}"
             |        }
             |    }
             |}""".stripMargin)

      assertThat(pushServer.retrieveRecordedRequests(HttpRequest.request().withPath(PUSH_URL_PATH)).toSeq.asJava)
        .hasSizeGreaterThanOrEqualTo(1)
        .anySatisfy(bodyAssert)
    }
  }

  @Test
  def shouldPushEmailDeliveryChangeWhenUserReceivesEmail(server: GuiceJamesServer, pushServer: ClientAndServer): Unit = {
    setupPushSubscriptionForBob(pushServer)

    sendEmailToBob(server)

    awaitAtMostTenSeconds.untilAsserted { () =>
      val bodyAssert: Consumer[HttpRequest] = request => assertThatJson(request.getBodyAsString)
        .isEqualTo(
          s"""{
             |    "@type": "StateChange",
             |    "changed": {
             |        "$bobAccountId": {
             |          "EmailDelivery": "$${json-unit.any-string}"
             |        }
             |    }
             |}""".stripMargin)

      assertThat(pushServer.retrieveRecordedRequests(HttpRequest.request().withPath(PUSH_URL_PATH)).toSeq.asJava)
        .hasSizeGreaterThanOrEqualTo(1)
        .anySatisfy(bodyAssert)
    }
  }

  @Test
  def shouldNotPushEmailDeliveryChangeWhenUserCreatesDraftEmail(server: GuiceJamesServer, pushServer: ClientAndServer): Unit = {
    setupPushSubscriptionForBob(pushServer)

    val mailboxId = server.getProbe(classOf[MailboxProbeImpl]).getMailboxId("#private", bobUsername.asString(), MailboxConstants.INBOX)
    val request =
      s"""{
         |  "using": ["urn:ietf:params:jmap:core", "urn:ietf:params:jmap:mail"],
         |  "methodCalls": [
         |    ["Email/set", {
         |      "accountId": "$bobAccountId",
         |      "create": {
         |        "aaaaaa":{
         |          "mailboxIds": {
         |             "${mailboxId.serialize}": true
         |          },
         |          "to": [{"email": "rcpt1@apache.org"}, {"email": "rcpt2@apache.org"}],
         |          "from": [{"email": "${bobUsername.asString}"}]
         |        }
         |      }
         |    }, "c1"]]
         |}""".stripMargin

    `given`
      .header(ACCEPT.toString, ACCEPT_RFC8621_VERSION_HEADER)
      .body(request)
    .when
      .post
    .`then`
      .statusCode(SC_OK)

    awaitAtMostTenSeconds.untilAsserted { () =>
      val bodyAssert: Consumer[HttpRequest] = request => assertThatJson(request.getBodyAsString)
        .isNotEqualTo(
          s"""{
             |    "@type": "StateChange",
             |    "changed": {
             |        "$bobAccountId": {
             |          "EmailDelivery": "$${json-unit.any-string}"
             |        }
             |    }
             |}""".stripMargin)

      assertThat(pushServer.retrieveRecordedRequests(HttpRequest.request().withPath(PUSH_URL_PATH)).toSeq.asJava)
        .allSatisfy(bodyAssert)
    }
  }

  @Test
  def shouldNotPushEmailDeliveryChangeWhenUserSendsEmail(server: GuiceJamesServer, pushServer: ClientAndServer): Unit = {
    val messageId: MessageId = prepareDraftMessage(server)
    setupPushSubscriptionForBob(pushServer)

    val requestBob =
      s"""{
         |  "using": ["urn:ietf:params:jmap:core", "urn:ietf:params:jmap:mail", "urn:ietf:params:jmap:submission"],
         |  "methodCalls": [
         |     ["EmailSubmission/set", {
         |       "accountId": "$bobAccountId",
         |       "create": {
         |         "k1490": {
         |           "identityId": "${identityIdOf(bobUsername)}",
         |           "emailId": "${messageId.serialize}",
         |           "envelope": {
         |             "mailFrom": {"email": "${bobUsername.asString}"},
         |             "rcptTo": [{"email": "${andreUsername.asString}"}]
         |           }
         |         }
         |    }
         |  }, "c1"]]
         |}""".stripMargin

    `given`
      .header(ACCEPT.toString, ACCEPT_RFC8621_VERSION_HEADER)
      .body(requestBob)
    .when
      .post
    .`then`
      .statusCode(SC_OK)

    awaitAtMostTenSeconds.untilAsserted { () =>
      val bodyAssert: Consumer[HttpRequest] = request => assertThatJson(request.getBodyAsString)
        .isNotEqualTo(
          s"""{
             |    "@type": "StateChange",
             |    "changed": {
             |        "$bobAccountId": {
             |          "EmailDelivery": "$${json-unit.any-string}"
             |        }
             |    }
             |}""".stripMargin)

      assertThat(pushServer.retrieveRecordedRequests(HttpRequest.request().withPath(PUSH_URL_PATH)).toSeq.asJava)
        .allSatisfy(bodyAssert)
    }
  }

  @Test
  def webPushShouldNotPushToPushServerWhenExpiredSubscription(server: GuiceJamesServer, pushServer: ClientAndServer, clock: UpdatableTickingClock): Unit = {
    val bodyRequestOnPushServer: AtomicReference[String] = setupPushServerCallback(pushServer)

    val pushSubscriptionId: String = createPushSubscription(pushServer)
    awaitAtMostTenSeconds.untilAsserted { () =>
      val bodyAssert: Consumer[HttpRequest] = request => assertThatJson(request.getBodyAsString)
        .isEqualTo(
          s"""{
             |    "@type": "PushVerification",
             |    "pushSubscriptionId": "$pushSubscriptionId",
             |    "verificationCode": "$${json-unit.any-string}"
             |}""".stripMargin)

      assertThat(pushServer.retrieveRecordedRequests(HttpRequest.request().withPath(PUSH_URL_PATH)).toSeq.asJava)
        .anySatisfy(bodyAssert)
    }

    val verificationCode: String = Json.parse(bodyRequestOnPushServer.get()).asInstanceOf[JsObject]
      .value("verificationCode")
      .asInstanceOf[JsString]
      .value

    val updateVerificationCodeResponse: String = updateValidateVerificationCode(pushSubscriptionId, verificationCode)

    assertThatJson(updateVerificationCodeResponse)
      .isEqualTo(
        s"""{
           |    "sessionState": "${SESSION_STATE.value}",
           |    "methodResponses": [
           |        [
           |            "PushSubscription/set",
           |            {
           |                "updated": {
           |                    "$pushSubscriptionId": {}
           |                }
           |            },
           |            "c1"
           |        ]
           |    ]
           |}""".stripMargin)

    clock.setInstant(clock.instant().plus(8, ChronoUnit.DAYS))

    sendEmailToBob(server)

    TimeUnit.MILLISECONDS.sleep(200)

    val bodyAssert: Consumer[HttpRequest] = request => assertThatJson(request.getBodyAsString)
      .isNotEqualTo(
        s"""{
           |    "@type": "StateChange",
           |    "changed": {
           |        "$bobAccountId": {
           |          "Mailbox": "$${json-unit.any-string}"
           |        }
           |    }
           |}""".stripMargin)

    assertThat(pushServer.retrieveRecordedRequests(HttpRequest.request().withPath(PUSH_URL_PATH)).toSeq.asJava)
      .allSatisfy(bodyAssert)
  }

  @Test
  def webPushShouldNotPushToPushServerWhenDeletedSubscription(server: GuiceJamesServer, pushServer: ClientAndServer): Unit = {
    val bodyRequestOnPushServer: AtomicReference[String] = setupPushServerCallback(pushServer)

    val pushSubscriptionId: String = createPushSubscription(pushServer)
    awaitAtMostTenSeconds.untilAsserted { () =>
      val bodyAssert: Consumer[HttpRequest] = request => assertThatJson(request.getBodyAsString)
        .isEqualTo(
          s"""{
             |    "@type": "PushVerification",
             |    "pushSubscriptionId": "$pushSubscriptionId",
             |    "verificationCode": "$${json-unit.any-string}"
             |}""".stripMargin)

      assertThat(pushServer.retrieveRecordedRequests(HttpRequest.request().withPath(PUSH_URL_PATH)).toSeq.asJava)
        .anySatisfy(bodyAssert)
    }

    val verificationCode: String = Json.parse(bodyRequestOnPushServer.get()).asInstanceOf[JsObject]
      .value("verificationCode")
      .asInstanceOf[JsString]
      .value

    val updateVerificationCodeResponse: String = updateValidateVerificationCode(pushSubscriptionId, verificationCode)

    assertThatJson(updateVerificationCodeResponse)
      .isEqualTo(
        s"""{
           |    "sessionState": "${SESSION_STATE.value}",
           |    "methodResponses": [
           |        [
           |            "PushSubscription/set",
           |            {
           |                "updated": {
           |                    "$pushSubscriptionId": {}
           |                }
           |            },
           |            "c1"
           |        ]
           |    ]
           |}""".stripMargin)

    val pushSubscriptionProbe: PushSubscriptionProbe = server.getProbe(classOf[PushSubscriptionProbe])

    `given`
      .body(
        s"""{
           |    "using": ["urn:ietf:params:jmap:core"],
           |    "methodCalls": [
           |      [
           |        "PushSubscription/set",
           |        {
           |            "destroy": ["$pushSubscriptionId"]
           |        },
           |        "c1"
           |      ]
           |    ]
           |  }""".stripMargin)
    .when
      .post
    .`then`
      .statusCode(SC_OK)

    sendEmailToBob(server)

    TimeUnit.MILLISECONDS.sleep(200)

    val bodyAssert: Consumer[HttpRequest] = request => assertThatJson(request.getBodyAsString)
      .isNotEqualTo(
        s"""{
           |    "@type": "StateChange",
           |    "changed": {
           |        "$bobAccountId": {
           |          "Mailbox": "$${json-unit.any-string}"
           |        }
           |    }
           |}""".stripMargin)

    assertThat(pushServer.retrieveRecordedRequests(HttpRequest.request().withPath(PUSH_URL_PATH)).toSeq.asJava)
      .allSatisfy(bodyAssert)
  }

  @Test
  def webPushShouldNotPushToPushServerWhenNotValidatedCode(server: GuiceJamesServer, pushServer: ClientAndServer): Unit = {
    setupPushServerCallback(pushServer)

    createPushSubscription(pushServer)

    sendEmailToBob(server)

    TimeUnit.MILLISECONDS.sleep(200)

    val bodyAssert: Consumer[HttpRequest] = request => assertThatJson(request.getBodyAsString)
      .isNotEqualTo(
        s"""{
           |    "@type": "StateChange",
           |    "changed": {
           |        "$bobAccountId": {
           |          "Mailbox": "$${json-unit.any-string}"
           |        }
           |    }
           |}""".stripMargin)

    assertThat(pushServer.retrieveRecordedRequests(HttpRequest.request().withPath(PUSH_URL_PATH)).toSeq.asJava)
      .allSatisfy(bodyAssert)
  }

  @Test
  def correctBehaviourShouldSuccessWhenEncryptionKeys(server: GuiceJamesServer, pushServer: ClientAndServer): Unit = {
    val bodyRequestOnPushServer: AtomicReference[Array[Byte]] = new AtomicReference()

    pushServer
      .when(request
        .withPath(PUSH_URL_PATH)
        .withMethod("POST"))
      .respond(new ExpectationResponseCallback() {
        override def handle(httpRequest: HttpRequest): HttpResponse = {
          bodyRequestOnPushServer.set(httpRequest.getBodyAsRawBytes)
          response()
            .withStatusCode(HttpStatus.SC_CREATED)
        }
      })

    val uaKeyPair: KeyPair = EllipticCurves.generateKeyPair(CurveType.NIST_P256)
    val uaPublicKey: ECPublicKey = uaKeyPair.getPublic.asInstanceOf[ECPublicKey]
    val uaPrivateKey: ECPrivateKey = uaKeyPair.getPrivate.asInstanceOf[ECPrivateKey]
    val authSecret: Array[Byte] = "secret123secret1".getBytes

    val p256dh: String = Base64.getUrlEncoder.encodeToString(uaPublicKey.getEncoded)
    val auth: String = Base64.getUrlEncoder.encodeToString(authSecret)

    val pushSubscriptionId: String = `given`
      .body(
        s"""{
           |    "using": ["urn:ietf:params:jmap:core"],
           |    "methodCalls": [
           |      [
           |        "PushSubscription/set",
           |        {
           |            "create": {
           |                "4f29": {
           |                  "deviceClientId": "a889-ffea-910",
           |                  "url": "${getPushServerUrl(pushServer)}",
           |                  "types": ["Mailbox"],
           |                  "keys": {
           |                    "p256dh": "$p256dh",
           |                    "auth": "$auth"
           |                  }
           |                }
           |              }
           |        },
           |        "c1"
           |      ]
           |    ]
           |  }""".stripMargin)
    .when
      .post
    .`then`
      .statusCode(SC_OK)
      .extract()
      .jsonPath()
      .get("methodResponses[0][1].created.4f29.id")

    awaitAtMostTenSeconds.untilAsserted { () =>
      val bodyAssert: Consumer[HttpRequest] = request => assertThatJson(request.getBodyAsString)
        .isNotEqualTo(
          s"""{
             |    "@type": "PushVerification",
             |    "pushSubscriptionId": "$pushSubscriptionId",
             |    "verificationCode": "$${json-unit.any-string}"
             |}""".stripMargin)

      assertThat(pushServer.retrieveRecordedRequests(HttpRequest.request().withPath(PUSH_URL_PATH)).toSeq.asJava)
        .hasSizeGreaterThanOrEqualTo(1)
        .allSatisfy(bodyAssert)
    }

    val hybridDecrypt: WebPushHybridDecrypt = new WebPushHybridDecrypt.Builder()
      .withAuthSecret(authSecret)
      .withRecipientPublicKey(uaPublicKey)
      .withRecipientPrivateKey(uaPrivateKey)
      .build

    val decryptBodyRequestOnPushServer: String = new String(hybridDecrypt.decrypt(bodyRequestOnPushServer.get(), null), StandardCharsets.UTF_8)

    val verificationCode: String = Json.parse(decryptBodyRequestOnPushServer).asInstanceOf[JsObject]
      .value("verificationCode")
      .asInstanceOf[JsString]
      .value

    updateValidateVerificationCode(pushSubscriptionId, verificationCode)

    sendEmailToBob(server)

    awaitAtMostTenSeconds.untilAsserted { () =>
      pushServer.verify(HttpRequest.request()
        .withPath(PUSH_URL_PATH),
        VerificationTimes.atLeast(1))
    }

    assertThatJson(new String(hybridDecrypt.decrypt(bodyRequestOnPushServer.get(), null), StandardCharsets.UTF_8))
      .isEqualTo(
        s"""{
           |    "@type": "StateChange",
           |    "changed": {
           |        "$bobAccountId": {
           |          "Mailbox": "$${json-unit.ignore}"
           |        }
           |    }
           |}""".stripMargin)
  }

  private def prepareDraftMessage(server: GuiceJamesServer) = {
    val message: Message = Message.Builder
      .of
      .setSubject("test")
      .setSender(bobUsername.asString)
      .setFrom(bobUsername.asString)
      .setTo(andreUsername.asString)
      .setBody("testmail", StandardCharsets.UTF_8)
      .build
    val bobDraftsPath = MailboxPath.forUser(bobUsername, DefaultMailboxes.DRAFTS)
    server.getProbe(classOf[MailboxProbeImpl]).createMailbox(bobDraftsPath)
    val messageId: MessageId = server.getProbe(classOf[MailboxProbeImpl]).appendMessage(bobUsername.asString(), bobDraftsPath, AppendCommand.builder()
      .build(message))
      .getMessageId
    messageId
  }

  private def setupPushSubscriptionForBob(pushServer: ClientAndServer) = {
    val bodyRequestOnPushServer: AtomicReference[String] = setupPushServerCallback(pushServer)

    val pushSubscriptionId: String = `given`
      .body(
        s"""{
           |    "using": ["urn:ietf:params:jmap:core"],
           |    "methodCalls": [
           |      [
           |        "PushSubscription/set",
           |        {
           |            "create": {
           |                "4f29": {
           |                  "deviceClientId": "a889-ffea-910",
           |                  "url": "${getPushServerUrl(pushServer)}",
           |                  "types": ["EmailDelivery"]
           |                }
           |              }
           |        },
           |        "c1"
           |      ]
           |    ]
           |  }""".stripMargin)
    .when
      .post
    .`then`
      .statusCode(SC_OK)
      .extract()
      .jsonPath()
      .get("methodResponses[0][1].created.4f29.id")

    awaitAtMostTenSeconds.untilAsserted { () =>

      val bodyAssert: Consumer[HttpRequest] = request => assertThatJson(request.getBodyAsString)
        .isEqualTo(
          s"""{
             |    "@type": "PushVerification",
             |    "pushSubscriptionId": "$pushSubscriptionId",
             |    "verificationCode": "$${json-unit.any-string}"
             |}""".stripMargin)

      assertThat(pushServer.retrieveRecordedRequests(HttpRequest.request().withPath(PUSH_URL_PATH)).toSeq.asJava)
        .anySatisfy(bodyAssert)
    }

    val verificationCode: String = Json.parse(bodyRequestOnPushServer.get()).asInstanceOf[JsObject]
      .value("verificationCode")
      .asInstanceOf[JsString]
      .value

    val updateVerificationCodeResponse: String = updateValidateVerificationCode(pushSubscriptionId, verificationCode)

    assertThatJson(updateVerificationCodeResponse)
      .isEqualTo(
        s"""{
           |    "sessionState": "${SESSION_STATE.value}",
           |    "methodResponses": [
           |        [
           |            "PushSubscription/set",
           |            {
           |                "updated": {
           |                    "$pushSubscriptionId": {}
           |                }
           |            },
           |            "c1"
           |        ]
           |    ]
           |}""".stripMargin)
  }
}
