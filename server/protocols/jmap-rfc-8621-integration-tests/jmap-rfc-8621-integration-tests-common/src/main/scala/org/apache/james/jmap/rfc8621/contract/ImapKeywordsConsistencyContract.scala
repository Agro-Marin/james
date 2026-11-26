/****************************************************************
 * Licensed to the Apache Software Foundation (ASF) under one   *
 * or more contributor license agreements.  See the NOTICE file *
 * distributed with this work for additional information        *
 * regarding copyright ownership.  The ASF licenses this file   *
 * to you under the Apache License, Version 2.0 (the            *
 * "License"); you may not use this file except in compliance   *
 * with the License.  You may obtain a copy of the License at   *
 *                                                              *
 * http://www.apache.org/licenses/LICENSE-2.0                   *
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
import java.util
import java.util.UUID
import java.util.concurrent.TimeUnit

import com.google.common.hash.Hashing
import io.netty.handler.codec.http.HttpHeaderNames.ACCEPT
import io.restassured.RestAssured
import io.restassured.RestAssured.`given`
import io.restassured.http.ContentType.JSON
import net.javacrumbs.jsonunit.assertj.JsonAssertions.assertThatJson
import org.apache.http.HttpStatus.SC_OK
import org.apache.james.GuiceJamesServer
import org.apache.james.core.Username
import org.apache.james.jmap.JMAPTestingConstants.{DOMAIN, LOCALHOST_IP}
import org.apache.james.jmap.http.UserCredential
import org.apache.james.jmap.rfc8621.contract.Fixture.{ACCEPT_RFC8621_VERSION_HEADER, BOB_PASSWORD, authScheme, baseRequestSpecBuilder}
import org.apache.james.mailbox.DefaultMailboxes
import org.apache.james.mailbox.MessageManager.AppendCommand
import org.apache.james.mailbox.model.{MailboxConstants, MailboxPath, MessageId}
import org.apache.james.mime4j.dom.Message
import org.apache.james.modules.MailboxProbeImpl
import org.apache.james.modules.protocols.ImapGuiceProbe
import org.apache.james.utils.{DataProbeImpl, TestIMAPClient}
import org.assertj.core.api.Assertions.assertThat
import org.awaitility.Awaitility
import org.awaitility.Durations.ONE_HUNDRED_MILLISECONDS
import org.junit.jupiter.api.{BeforeEach, Disabled, Test}
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.ValueSource

import scala.jdk.CollectionConverters._

object ImapKeywordsConsistencyContext {
  case class TestContext(bobUsername: Username, bobAccountId: String, andreUsername: Username)
  val currentContext: java.util.concurrent.atomic.AtomicReference[TestContext] = new java.util.concurrent.atomic.AtomicReference[TestContext]()
}

object ImapKeywordsConsistencyContract {}

trait ImapKeywordsConsistencyContract {
  import ImapKeywordsConsistencyContext.currentContext

  def bobUsername: Username = currentContext.get().bobUsername
  def bobAccountId: String = currentContext.get().bobAccountId
  def andreUsername: Username = currentContext.get().andreUsername
  def bobInboxPath: MailboxPath = MailboxPath.forUser(bobUsername, DefaultMailboxes.INBOX)

  private lazy val slowPacedPollInterval = ONE_HUNDRED_MILLISECONDS
  private lazy val calmlyAwait = Awaitility.`with`
    .pollInterval(slowPacedPollInterval)
    .and.`with`.pollDelay(slowPacedPollInterval)
    .await
  private lazy val awaitAtMostOneMinute = calmlyAwait.atMost(1, TimeUnit.MINUTES)

  def imapClient: TestIMAPClient

  @BeforeEach
  def setUp(server: GuiceJamesServer): Unit = {
    val uniqueSuffix = UUID.randomUUID().toString.replace("-", "").take(8)
    val bob = Username.fromLocalPartWithDomain(s"bob$uniqueSuffix", DOMAIN)
    val andre = Username.fromLocalPartWithDomain(s"andre$uniqueSuffix", DOMAIN)
    currentContext.set(ImapKeywordsConsistencyContext.TestContext(
      bob, Hashing.sha256().hashString(bob.asString(), StandardCharsets.UTF_8).toString, andre))
    server.getProbe(classOf[DataProbeImpl])
      .fluent
      .addDomain(DOMAIN)
      .addUser(bob.asString, BOB_PASSWORD)

    val mailboxProbe = server.getProbe(classOf[MailboxProbeImpl])
    mailboxProbe.createMailbox(MailboxConstants.USER_NAMESPACE, bob.asString, DefaultMailboxes.INBOX)
    mailboxProbe.createMailbox(MailboxConstants.USER_NAMESPACE, bob.asString, DefaultMailboxes.ARCHIVE)
    mailboxProbe.createMailbox(MailboxConstants.USER_NAMESPACE, bob.asString, DefaultMailboxes.TRASH)

    RestAssured.requestSpecification = baseRequestSpecBuilder(server)
      .setAuth(authScheme(UserCredential(bob, BOB_PASSWORD)))
      .build
  }

  @ParameterizedTest
  @ValueSource(strings = Array(
    DefaultMailboxes.INBOX,
    DefaultMailboxes.ARCHIVE
  ))
  def emailGetShouldUnionKeywordsWhenInconsistencyCreatedViaImap(mailbox: String, server: GuiceJamesServer): Unit = {
    val messageId = appendMessageToInbox(server)

    copyMessageFromInboxToArchive(server, messageId)
    awaitAtMostOneMinute.until(() => listMessageIdsArchive(server).size == 1)

    imapClient.connect(LOCALHOST_IP, server.getProbe(classOf[ImapGuiceProbe]).getImapPort)
      .login(bobUsername, BOB_PASSWORD)
      .select(mailbox)

    imapClient.setFlagsForAllMessagesInMailbox("\\Flagged")

    val ids = listMessageIds().asScala.toList

    assertThat(ids.size).isEqualTo(1)
    assertThat(ids).isEqualTo(List(messageId.serialize))

    val idString = concatMessageIds(ids)
    val response = getMessagesByIds(idString)

    assertThatJson(response)
      .inPath("methodResponses[0][1].list[0].keywords")
      .isEqualTo("{\"$flagged\": true}")
  }

  @Disabled("No intersection on JMAP RFC, all keywords are just unioned")
  @ParameterizedTest
  @ValueSource(strings = Array(
    DefaultMailboxes.INBOX,
    DefaultMailboxes.ARCHIVE
  ))
  def emailGetShouldIntersectDraftWhenInconsistencyCreatedViaImap(mailbox: String, server: GuiceJamesServer): Unit = {
    val messageId = appendMessageToInbox(server)

    copyMessageFromInboxToArchive(server, messageId)
    awaitAtMostOneMinute.until(() => listMessageIdsArchive(server).size == 1)

    imapClient.connect(LOCALHOST_IP, server.getProbe(classOf[ImapGuiceProbe]).getImapPort)
      .login(bobUsername, BOB_PASSWORD)
      .select(mailbox)

    imapClient.setFlagsForAllMessagesInMailbox("\\Draft")

    val ids = listMessageIds().asScala.toList

    assertThat(ids.size).isEqualTo(1)
    assertThat(ids).isEqualTo(List(messageId.serialize))

    val idString = concatMessageIds(ids)
    val response = getMessagesByIds(idString)

    assertThatJson(response)
      .inPath("methodResponses[0][1].list[0].keywords")
      .isEqualTo("")
  }

  @Test
  def emailQueryShouldReturnMatchingMessageIdWhenMatchingInAtLeastOneMailbox(server: GuiceJamesServer): Unit = {
    val messageId = appendMessageToInbox(server)

    copyMessageFromInboxToArchive(server, messageId)
    awaitAtMostOneMinute.until(() => listMessageIdsArchive(server).size == 1)

    imapClient.connect(LOCALHOST_IP, server.getProbe(classOf[ImapGuiceProbe]).getImapPort)
      .login(bobUsername, BOB_PASSWORD)
      .select(DefaultMailboxes.ARCHIVE)

    imapClient.setFlagsForAllMessagesInMailbox("\\Flagged")

    val ids = listMessageIdsBykeyword("$Flagged").asScala.toList

    assertThat(ids.size).isEqualTo(1)
    assertThat(ids).isEqualTo(List(messageId.serialize))
  }

  @Test
  def emailQueryInSpecificMailboxShouldReturnMessageIdWhenMatching(server: GuiceJamesServer): Unit = {
    val messageId = appendMessageToInbox(server)

    copyMessageFromInboxToArchive(server, messageId)
    awaitAtMostOneMinute.until(() => listMessageIdsArchive(server).size == 1)

    imapClient.connect(LOCALHOST_IP, server.getProbe(classOf[ImapGuiceProbe]).getImapPort)
      .login(bobUsername, BOB_PASSWORD)
      .select(DefaultMailboxes.ARCHIVE)

    imapClient.setFlagsForAllMessagesInMailbox("\\Flagged")

    val ids = listMessageIdsByMailboxAndKeyword(server, DefaultMailboxes.ARCHIVE, "$Flagged").asScala.toList

    assertThat(ids.size).isEqualTo(1)
    assertThat(ids).isEqualTo(List(messageId.serialize))
  }

  @Test
  def emailQueryInSpecificMailboxShouldSkipMessageIdWhenNotMatching(server: GuiceJamesServer): Unit = {
    val messageId = appendMessageToInbox(server)

    copyMessageFromInboxToArchive(server, messageId)
    awaitAtMostOneMinute.until(() => listMessageIdsArchive(server).size == 1)

    imapClient.connect(LOCALHOST_IP, server.getProbe(classOf[ImapGuiceProbe]).getImapPort)
      .login(bobUsername, BOB_PASSWORD)
      .select(DefaultMailboxes.ARCHIVE)

    imapClient.setFlagsForAllMessagesInMailbox("\\Flagged")

    val ids = listMessageIdsByMailboxAndKeyword(server, DefaultMailboxes.INBOX, "$Flagged").asScala.toList

    assertThat(ids.size).isEqualTo(0)
  }

  @Test
  def emailSetShouldSucceedToSolveKeywordsConflictsIntroducedViaImapUponFlagsAddition(server: GuiceJamesServer): Unit = {
    val messageId = appendMessageToInbox(server)

    copyMessageFromInboxToArchive(server, messageId)
    awaitAtMostOneMinute.until(() => listMessageIdsArchive(server).size == 1)

    imapClient.connect(LOCALHOST_IP, server.getProbe(classOf[ImapGuiceProbe]).getImapPort)
      .login(bobUsername, BOB_PASSWORD)
      .select(DefaultMailboxes.ARCHIVE)

    imapClient.setFlagsForAllMessagesInMailbox("\\Flagged")

    emailSetFlags(messageId, "$Flagged")

    val idsArchive = listMessageIdsByMailboxAndKeyword(server, DefaultMailboxes.ARCHIVE, "$Flagged").asScala.toList

    assertThat(idsArchive.size).isEqualTo(1)

    assertThat(idsArchive).isEqualTo(List(messageId.serialize))

    val idsInbox = listMessageIdsByMailboxAndKeyword(server, DefaultMailboxes.INBOX, "$Flagged").asScala.toList

    assertThat(idsInbox.size).isEqualTo(1)

    assertThat(idsInbox).isEqualTo(List(messageId.serialize))
  }

  @Test
  def emailSetShouldIgnoreKeywordsConflictIntroducedViaImapUponFlagsDeletionWithEmailQuery(server: GuiceJamesServer): Unit = {
    val messageId = appendMessageToInbox(server)

    copyMessageFromInboxToArchive(server, messageId)
    awaitAtMostOneMinute.until(() => listMessageIdsArchive(server).size == 1)

    imapClient.connect(LOCALHOST_IP, server.getProbe(classOf[ImapGuiceProbe]).getImapPort)
      .login(bobUsername, BOB_PASSWORD)
      .select(DefaultMailboxes.ARCHIVE)

    imapClient.setFlagsForAllMessagesInMailbox("\\Flagged")

    emailSetFlags(messageId, "$Answered")

    val idsArchive = listMessageIdsByMailboxAndKeyword(server, DefaultMailboxes.ARCHIVE, "$Flagged").asScala.toList

    assertThat(idsArchive.size).isEqualTo(0)

    val idsInbox = listMessageIdsByMailboxAndKeyword(server, DefaultMailboxes.INBOX, "$Flagged").asScala.toList

    assertThat(idsInbox.size).isEqualTo(0)

    val idsAnsweredArchive = listMessageIdsByMailboxAndKeyword(server, DefaultMailboxes.ARCHIVE, "$Answered").asScala.toList

    assertThat(idsAnsweredArchive.size).isEqualTo(1)

    assertThat(idsAnsweredArchive).isEqualTo(List(messageId.serialize))

    val idsAnsweredInbox = listMessageIdsByMailboxAndKeyword(server, DefaultMailboxes.INBOX, "$Answered").asScala.toList

    assertThat(idsAnsweredInbox.size).isEqualTo(1)

    assertThat(idsAnsweredInbox).isEqualTo(List(messageId.serialize))
  }

  @Test
  def emailSetShouldIgnoreKeywordsConflictIntroducedViaImapUponFlagsDeletionWithEmailGet(server: GuiceJamesServer): Unit = {
    val messageId = appendMessageToInbox(server)

    copyMessageFromInboxToArchive(server, messageId)
    awaitAtMostOneMinute.until(() => listMessageIdsArchive(server).size == 1)

    imapClient.connect(LOCALHOST_IP, server.getProbe(classOf[ImapGuiceProbe]).getImapPort)
      .login(bobUsername, BOB_PASSWORD)
      .select(DefaultMailboxes.ARCHIVE)

    imapClient.setFlagsForAllMessagesInMailbox("\\Flagged")

    emailSetFlags(messageId, "$Answered")

    val ids = listMessageIds().asScala.toList

    assertThat(ids.size).isEqualTo(1)
    assertThat(ids).isEqualTo(List(messageId.serialize))

    val idString = concatMessageIds(ids)
    val response = getMessagesByIds(idString)

    assertThatJson(response)
      .inPath("methodResponses[0][1].list[0].keywords")
      .isEqualTo("{\"$answered\": true}")
  }

  private def appendMessageToInbox(server: GuiceJamesServer): MessageId = {
    val message = Message.Builder
      .of
      .setSubject("test")
      .setSender(andreUsername.asString)
      .setFrom("andreUsername <" + andreUsername.asString + ">")
      .setTo(bobUsername.asString)
      .setSubject("My awesome subject")
      .setBody("This is the content", StandardCharsets.UTF_8)
      .build

    server.getProbe(classOf[MailboxProbeImpl])
      .appendMessage(bobUsername.asString(), bobInboxPath, AppendCommand.builder().build(message))
      .getMessageId
  }

  def moveMessageFromInboxToArchive(server: GuiceJamesServer, messageId: MessageId): Unit = {
    val archiveMailboxId = server.getProbe(classOf[MailboxProbeImpl])
      .getMailboxId(MailboxConstants.USER_NAMESPACE, bobUsername.asString, DefaultMailboxes.ARCHIVE)

    val request =
      s"""{
         |  "using": [
         |    "urn:ietf:params:jmap:core",
         |    "urn:ietf:params:jmap:mail"],
         |  "methodCalls": [
         |    ["Email/set", {
         |      "accountId": "$bobAccountId",
         |      "update": {
         |        "${messageId.serialize}": {
         |          "mailboxIds": {
         |            "${archiveMailboxId.serialize}": true
         |          }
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
  }

  def copyMessageFromInboxToArchive(server: GuiceJamesServer, messageId: MessageId): Unit = {
    val inboxId = server.getProbe(classOf[MailboxProbeImpl])
      .getMailboxId(MailboxConstants.USER_NAMESPACE, bobUsername.asString, DefaultMailboxes.INBOX)
    val archiveMailboxId = server.getProbe(classOf[MailboxProbeImpl])
      .getMailboxId(MailboxConstants.USER_NAMESPACE, bobUsername.asString, DefaultMailboxes.ARCHIVE)

    val request =
      s"""{
         |  "using": [
         |    "urn:ietf:params:jmap:core",
         |    "urn:ietf:params:jmap:mail"],
         |  "methodCalls": [
         |    ["Email/set", {
         |      "accountId": "$bobAccountId",
         |      "update": {
         |        "${messageId.serialize}": {
         |          "mailboxIds": {
         |            "${inboxId.serialize}": true,
         |            "${archiveMailboxId.serialize}": true
         |          }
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
  }

  def listMessageIds(): util.ArrayList[String] = {
    val request =
      s"""{
         |  "using": ["urn:ietf:params:jmap:core","urn:ietf:params:jmap:mail"],
         |  "methodCalls": [[
         |    "Email/query",
         |    {
         |      "accountId": "$bobAccountId"
         |    },
         |    "c1"]]
         |}""".stripMargin

    `given`
      .header(ACCEPT.toString, ACCEPT_RFC8621_VERSION_HEADER)
      .body(request)
    .when
      .post()
    .`then`
      .statusCode(SC_OK)
      .extract
      .body
      .path("methodResponses[0][1].ids")
  }

  def listMessageIdsBykeyword(keyword: String): util.ArrayList[String] = {
    val request =
      s"""{
         |  "using": ["urn:ietf:params:jmap:core","urn:ietf:params:jmap:mail"],
         |  "methodCalls": [[
         |    "Email/query",
         |    {
         |      "accountId": "$bobAccountId",
         |      "filter" : {
         |        "hasKeyword": "$keyword"
         |      }
         |    },
         |    "c1"]]
         |}""".stripMargin

    `given`
      .header(ACCEPT.toString, ACCEPT_RFC8621_VERSION_HEADER)
      .body(request)
    .when
      .post()
    .`then`
      .statusCode(SC_OK)
      .extract
      .body
      .path("methodResponses[0][1].ids")
  }

  def listMessageIdsArchive(server: GuiceJamesServer): util.ArrayList[String] = {
    val archiveMailboxId = server.getProbe(classOf[MailboxProbeImpl])
      .getMailboxId(MailboxConstants.USER_NAMESPACE, bobUsername.asString, DefaultMailboxes.ARCHIVE)

    val request =
      s"""{
         |  "using": ["urn:ietf:params:jmap:core","urn:ietf:params:jmap:mail"],
         |  "methodCalls": [[
         |    "Email/query",
         |    {
         |      "accountId": "$bobAccountId",
         |      "filter": {"inMailbox": "${archiveMailboxId.serialize}"}
         |    },
         |    "c1"]]
         |}""".stripMargin

    `given`
      .header(ACCEPT.toString, ACCEPT_RFC8621_VERSION_HEADER)
      .body(request)
    .when
      .post()
    .`then`
      .statusCode(SC_OK)
      .extract
      .body
      .path("methodResponses[0][1].ids")
  }

  def listMessageIdsByMailboxAndKeyword(server: GuiceJamesServer, mailbox: String, keyword: String): util.ArrayList[String] = {
    val mailboxId = server.getProbe(classOf[MailboxProbeImpl])
      .getMailboxId(MailboxConstants.USER_NAMESPACE, bobUsername.asString, mailbox)

    val request =
      s"""{
         |  "using": ["urn:ietf:params:jmap:core","urn:ietf:params:jmap:mail"],
         |  "methodCalls": [[
         |    "Email/query",
         |    {
         |      "accountId": "$bobAccountId",
         |      "filter": {
         |        "inMailbox": "${mailboxId.serialize}",
         |        "hasKeyword": "$keyword"
         |      }
         |    },
         |    "c1"]]
         |}""".stripMargin

    `given`
      .header(ACCEPT.toString, ACCEPT_RFC8621_VERSION_HEADER)
      .body(request)
    .when
      .post()
    .`then`
      .statusCode(SC_OK)
      .extract
      .body
      .path("methodResponses[0][1].ids")
  }

  def getMessagesByIds(idString: String): String = {
    val request =
      s"""{
         |  "using": ["urn:ietf:params:jmap:core","urn:ietf:params:jmap:mail", "urn:ietf:params:jmap:submission"],
         |  "methodCalls": [[
         |     "Email/get",
         |     {
         |       "accountId": "$bobAccountId",
         |       "ids": [$idString]
         |     },
         |     "c1"]]
         |}""".stripMargin

    `given`
      .header(ACCEPT.toString, ACCEPT_RFC8621_VERSION_HEADER)
      .body(request)
    .when
      .post()
    .`then`
      .statusCode(SC_OK)
      .contentType(JSON)
      .extract
      .body
      .asString
  }

  private def emailSetFlags(messageId: MessageId, flag: String): Unit = {
    val request =
      s"""{
         |  "using": ["urn:ietf:params:jmap:core", "urn:ietf:params:jmap:mail"],
         |  "methodCalls": [
         |    ["Email/set", {
         |      "accountId": "$bobAccountId",
         |      "update": {
         |        "${messageId.serialize}":{
         |          "keywords": {
         |            "$flag": true
         |          }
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
  }

  private def concatMessageIds(ids: List[String]): String =
    ids.map(id => "\"" + id + "\"")
      .mkString(",")
}
