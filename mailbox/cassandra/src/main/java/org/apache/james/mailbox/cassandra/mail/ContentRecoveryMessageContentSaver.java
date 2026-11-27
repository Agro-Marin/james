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

package org.apache.james.mailbox.cassandra.mail;

import static org.apache.james.blob.api.BlobStore.StoragePolicy.LOW_COST;

import org.apache.james.blob.api.BlobId;
import org.apache.james.blob.api.BlobStore;
import org.apache.james.blob.api.BlobStoreCacheCallback;
import org.apache.james.blob.api.BlobStoreDAO;
import org.apache.james.blob.api.BlobStoreDAO.BlobMetadata;
import org.apache.james.blob.api.BlobStoreDAO.BlobMetadataName;
import org.apache.james.blob.api.BlobStoreDAO.BlobMetadataValue;
import org.apache.james.blob.api.BlobStoreDAO.BytesBlob;

import com.google.common.io.ByteSource;

import reactor.core.publisher.Mono;
import reactor.util.function.Tuple2;
import reactor.util.function.Tuples;

public class ContentRecoveryMessageContentSaver implements MessageContentSaver {
    public static final String HEADER_BLOB_ID_SUFFIX = "_hdr";
    public static final BlobMetadataName BODY_BLOB_ID = new BlobMetadataName("body-blob-id");

    private final BlobStore blobStore;
    private final BlobStoreDAO blobStoreDAO;
    private final BlobId.Factory blobIdFactory;
    private final BlobStoreCacheCallback cacheCallback;

    public ContentRecoveryMessageContentSaver(BlobStore blobStore, BlobStoreDAO blobStoreDAO,
                                              BlobId.Factory blobIdFactory, BlobStoreCacheCallback cacheCallback) {
        this.blobStore = blobStore;
        this.blobStoreDAO = blobStoreDAO;
        this.blobIdFactory = blobIdFactory;
        this.cacheCallback = cacheCallback;
    }

    @Override
    public Mono<Tuple2<BlobId, BlobId>> saveContent(byte[] headerBytes, ByteSource bodyByteSource) {
        return Mono.from(blobStore.save(blobStore.getDefaultBucketName(), bodyByteSource, LOW_COST))
            .flatMap(bodyId -> saveHeaders(headerBytes, bodyId)
                .map(headerId -> Tuples.of(headerId, bodyId)));
    }

    private Mono<BlobId> saveHeaders(byte[] headerBytes, BlobId bodyId) {
        BlobId headerId = generateHeaderBlobId();
        BlobMetadata metadata = BlobMetadata.empty()
            .withMetadata(BODY_BLOB_ID, new BlobMetadataValue(bodyId.asString()));

        return Mono.from(blobStoreDAO.save(blobStore.getDefaultBucketName(), headerId, BytesBlob.of(headerBytes, metadata)))
            .then(Mono.from(cacheCallback.cacheIfNeeded(headerId, headerBytes)))
            .thenReturn(headerId);
    }

    private BlobId generateHeaderBlobId() {
        return blobIdFactory.random().withSuffix(HEADER_BLOB_ID_SUFFIX);
    }
}
