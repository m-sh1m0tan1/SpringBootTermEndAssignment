package com.example.springboottermendassignment.repository;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import software.amazon.awssdk.core.ResponseBytes;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.DeleteObjectRequest;
import software.amazon.awssdk.services.s3.model.GetObjectRequest;
import software.amazon.awssdk.services.s3.model.GetObjectResponse;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;

@ExtendWith(MockitoExtension.class)
class B2FileStorageRepositoryTest {

    private static final String BUCKET = "test-bucket";

    @Mock
    private S3Client s3Client;

    private FileStorageRepository repository;

    @BeforeEach
    void setUp() {
        repository = new B2FileStorageRepository(s3Client, BUCKET);
    }

    @Test
    @DisplayName("save は UUID のキーでバケットにデータを保存し、そのキーを返す")
    void saveUploadsDataToBucketWithUuidKey() throws Exception {
        byte[] data = "hello".getBytes();

        String key = repository.save(data);

        assertThat(key).hasSize(36);
        assertThat(UUID.fromString(key).toString()).isEqualTo(key);

        ArgumentCaptor<PutObjectRequest> requestCaptor = ArgumentCaptor.forClass(PutObjectRequest.class);
        ArgumentCaptor<RequestBody> bodyCaptor = ArgumentCaptor.forClass(RequestBody.class);
        verify(s3Client).putObject(requestCaptor.capture(), bodyCaptor.capture());

        assertThat(requestCaptor.getValue().bucket()).isEqualTo(BUCKET);
        assertThat(requestCaptor.getValue().key()).isEqualTo(key);
        assertThat(bodyCaptor.getValue().contentStreamProvider().newStream().readAllBytes()).isEqualTo(data);
    }

    @Test
    @DisplayName("save は呼ぶたびに別のキーを返す")
    void saveReturnsDifferentKeysEachTime() {
        String first = repository.save("a".getBytes());
        String second = repository.save("b".getBytes());

        assertThat(first).isNotEqualTo(second);
    }

    @Test
    @DisplayName("load は指定したキーのオブジェクトの中身を返す")
    void loadReturnsBytesOfObject() {
        byte[] bytes = "content".getBytes();
        when(s3Client.getObjectAsBytes(any(GetObjectRequest.class)))
                .thenReturn(ResponseBytes.fromByteArray(GetObjectResponse.builder().build(), bytes));

        byte[] result = repository.load("some-key");

        assertThat(result).isEqualTo(bytes);

        ArgumentCaptor<GetObjectRequest> captor = ArgumentCaptor.forClass(GetObjectRequest.class);
        verify(s3Client).getObjectAsBytes(captor.capture());
        assertThat(captor.getValue().bucket()).isEqualTo(BUCKET);
        assertThat(captor.getValue().key()).isEqualTo("some-key");
    }

    @Test
    @DisplayName("delete は指定したキーのオブジェクトをバケットから削除する")
    void deleteRemovesObjectFromBucket() {
        repository.delete("some-key");

        ArgumentCaptor<DeleteObjectRequest> captor = ArgumentCaptor.forClass(DeleteObjectRequest.class);
        verify(s3Client).deleteObject(captor.capture());
        assertThat(captor.getValue().bucket()).isEqualTo(BUCKET);
        assertThat(captor.getValue().key()).isEqualTo("some-key");
    }
}
