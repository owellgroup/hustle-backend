package com.hustle.service;

import com.hustle.config.AppProperties;
import com.hustle.exception.ApiException;
import io.minio.BucketExistsArgs;
import io.minio.GetObjectArgs;
import io.minio.GetPresignedObjectUrlArgs;
import io.minio.MakeBucketArgs;
import io.minio.MinioClient;
import io.minio.PutObjectArgs;
import io.minio.http.Method;
import java.io.InputStream;
import java.util.concurrent.TimeUnit;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

@Service
public class StorageService {
  private static final Logger log = LoggerFactory.getLogger(StorageService.class);
  private final String bucket;
  private final String endpoint;
  private final MinioClient internal;
  private final MinioClient signer;

  public StorageService(AppProperties props) {
    AppProperties.Minio minio = props.getMinio();
    this.bucket = minio.getBucket();
    this.endpoint = minio.getEndpoint();
    this.internal = client(minio.getEndpoint(), minio);
    this.signer = client(minio.getPublicEndpoint(), minio);
  }

  private MinioClient client(String endpoint, AppProperties.Minio minio) {
    return MinioClient.builder()
        .endpoint(endpoint)
        .credentials(minio.getAccessKey(), minio.getSecretKey())
        .region("us-east-1")
        .build();
  }

  @EventListener(ApplicationReadyEvent.class)
  public void prepare() {
    try {
      ensureBucket();
      log.info("MinIO bucket {} is ready at {}", bucket, endpoint);
    } catch (Exception ex) {
      log.warn("MinIO is not reachable at {}: {}", endpoint, ex.getMessage());
    }
  }

  public void put(String key, MultipartFile file, String contentType) {
    try {
      ensureBucket();
      internal.putObject(PutObjectArgs.builder()
          .bucket(bucket)
          .object(key)
          .stream(file.getInputStream(), file.getSize(), -1)
          .contentType(contentType)
          .build());
    } catch (ApiException ex) {
      throw ex;
    } catch (Exception ex) {
      throw new ApiException(HttpStatus.BAD_GATEWAY, "File storage is not available. Start MinIO and try again.");
    }
  }

  public InputStream get(String key) {
    try {
      return internal.getObject(GetObjectArgs.builder().bucket(bucket).object(key).build());
    } catch (Exception ex) {
      throw new ApiException(HttpStatus.BAD_GATEWAY, "That file could not be read from storage");
    }
  }

  public String presign(String key) {
    try {
      return signer.getPresignedObjectUrl(GetPresignedObjectUrlArgs.builder()
          .method(Method.GET)
          .bucket(bucket)
          .object(key)
          .expiry(20, TimeUnit.MINUTES)
          .build());
    } catch (Exception ex) {
      throw new ApiException(HttpStatus.BAD_GATEWAY, "Could not prepare the media link");
    }
  }

  private void ensureBucket() throws Exception {
    boolean exists = internal.bucketExists(BucketExistsArgs.builder().bucket(bucket).build());
    if (!exists) {
      internal.makeBucket(MakeBucketArgs.builder().bucket(bucket).build());
    }
  }
}
