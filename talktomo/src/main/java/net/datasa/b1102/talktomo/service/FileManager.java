package net.datasa.b1102.talktomo.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import net.coobird.thumbnailator.Thumbnails;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.CopyObjectRequest;
import software.amazon.awssdk.services.s3.model.DeleteObjectRequest;
import software.amazon.awssdk.services.s3.model.ObjectCannedACL;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.net.URL;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.UUID;

@Slf4j
@RequiredArgsConstructor
@Service
public class FileManager {

    private final S3Client s3Client;

    @Value("${cloud.aws.s3.bucket}")
    private String bucketName;

    /**
     * (기존 메소드 - 변경 없음)
     * 파일을 S3에 업로드하고 저장된 파일의 URL을 리턴합니다. (기본 경로 사용)
     * @param file 저장할 파일 정보
     * @return 저장된 파일의 전체 URL
     */
    public String uploadFile(MultipartFile file) throws IOException {
        // 기존 메소드 호출 시, 기본 디렉토리를 "" (없음)으로 하여 새 메소드를 호출합니다.
        return uploadFile(file, "");
    }

    /**
     * ✅ [추가] 파일을 지정된 디렉토리(폴더)에 업로드하는 메소드 (오버로딩)
     * @param file 저장할 파일 정보
     * @param directory S3 내에 저장할 디렉토리 경로 (예: "temp/", "profiles/")
     * @return 저장된 파일의 전체 URL
     */
    public String uploadFile(MultipartFile file, String directory) throws IOException {
        if (file == null || file.isEmpty()) {
            return null;
        }

        String originalFileName = file.getOriginalFilename();
        String extension = originalFileName.substring(originalFileName.lastIndexOf("."));
        String dateString = LocalDate.now().format(DateTimeFormatter.ofPattern("yyyyMMdd"));
        String uuidString = UUID.randomUUID().toString();
        // S3 key 생성 시, 전달받은 디렉토리 경로를 맨 앞에 추가합니다.
        String savedFileName = directory + dateString + "/" + uuidString + extension;

        PutObjectRequest putObjectRequest = PutObjectRequest.builder()
                .bucket(bucketName)
                .key(savedFileName)
                .contentType(file.getContentType())
                .contentLength(file.getSize())
                .acl(ObjectCannedACL.PUBLIC_READ)
                .build();

        s3Client.putObject(putObjectRequest, RequestBody.fromInputStream(file.getInputStream(), file.getSize()));

        return s3Client.utilities().getUrl(builder -> builder.bucket(bucketName).key(savedFileName)).toString();
    }


    /**
     * ✅ [추가] S3의 파일을 한 위치에서 다른 위치로 이동(복사 후 원본 삭제)합니다.
     * @param sourceFileUrl 원본 파일의 전체 URL
     * @param destinationDirectory 최종적으로 저장될 디렉토리 (예: "profiles/", "certifications/")
     * @return 이동된 파일의 새로운 URL
     */
    public String moveFile(String sourceFileUrl, String destinationDirectory) {
        if (!StringUtils.hasText(sourceFileUrl)) {
            return null;
        }

        try {
            // 1. 원본 파일의 키(경로)를 URL에서 추출합니다.
            URL url = new URL(sourceFileUrl);
            String sourceKey = url.getPath().substring(1);

            // 2. 파일 이름만 추출합니다. (예: "20250915/uuid.jpg")
            String fileName = sourceKey.substring(sourceKey.indexOf("/") + 1);

            // 3. 최종 목적지 키를 생성합니다. (예: "profiles/20250915/uuid.jpg")
            String destinationKey = destinationDirectory + fileName;

            // 4. S3에 복사 요청을 보냅니다.
            CopyObjectRequest copyReq = CopyObjectRequest.builder()
                    .sourceBucket(bucketName)
                    .sourceKey(sourceKey)
                    .destinationBucket(bucketName)
                    .destinationKey(destinationKey)
                    .acl(ObjectCannedACL.PUBLIC_READ) // 복사된 파일도 공개 읽기 가능하도록 설정
                    .build();

            s3Client.copyObject(copyReq);

            // 5. 원본 임시 파일을 삭제합니다.
            deleteFile(sourceFileUrl);

            // 6. 새로 복사된 파일의 URL을 반환합니다.
            return s3Client.utilities().getUrl(builder -> builder.bucket(bucketName).key(destinationKey)).toString();

        } catch (Exception e) {
            log.error("S3 파일 이동 실패: sourceUrl={}", sourceFileUrl, e);
            // 파일 이동 실패 시, 임시 파일이라도 삭제 시도 후 null 반환
            deleteFile(sourceFileUrl);
            return null;
        }
    }


    /**
     * (기존 메소드 - 변경 없음)
     * S3에서 파일을 삭제합니다.
     * @param fileUrl 삭제할 파일의 전체 URL
     * @return 파일 삭제 성공 여부
     */
    public boolean deleteFile(String fileUrl) {
        if (fileUrl == null || fileUrl.isEmpty()) {
            return false;
        }
        try {
            URL url = new URL(fileUrl);
            String key = url.getPath().substring(1);

            DeleteObjectRequest deleteObjectRequest = DeleteObjectRequest.builder()
                    .bucket(bucketName)
                    .key(key)
                    .build();

            s3Client.deleteObject(deleteObjectRequest);
            return true;
        } catch (Exception e) {
            log.error("S3 파일 삭제 실패: {}", fileUrl, e);
            return false;
        }
    }

    /**
     * (기존 메소드 - 로직 수정)
     * 이미지 파일로부터 썸네일을 생성하여 S3에 업로드합니다.
     * @param file 원본 이미지 파일
     * @return 생성된 썸네일의 전체 URL
     */
    public String createAndUploadThumbnail(MultipartFile file) throws IOException {
        return createAndUploadThumbnail(file, ""); // 기본 경로로 업로드
    }

    /**
     * ✅ [추가] 썸네일을 지정된 디렉토리에 업로드하는 메소드 (오버로딩)
     */
    public String createAndUploadThumbnail(MultipartFile file, String directory) throws IOException {
        ByteArrayOutputStream thumbOutput = new ByteArrayOutputStream();
        Thumbnails.of(file.getInputStream())
                .size(354, 472)
                .toOutputStream(thumbOutput);

        byte[] thumbBytes = thumbOutput.toByteArray();
        ByteArrayInputStream thumbInput = new ByteArrayInputStream(thumbBytes);

        String originalFileName = file.getOriginalFilename();
        String extension = originalFileName.substring(originalFileName.lastIndexOf("."));
        String dateString = LocalDate.now().format(DateTimeFormatter.ofPattern("yyyyMMdd"));
        String uuidString = UUID.randomUUID().toString();
        // S3 key 생성 시 디렉토리 경로 추가
        String thumbFileName = directory + dateString + "/" + uuidString + "_thumb" + extension;

        PutObjectRequest putObjectRequest = PutObjectRequest.builder()
                .bucket(bucketName)
                .key(thumbFileName)
                .contentType(file.getContentType())
                .contentLength((long) thumbBytes.length)
                .acl(ObjectCannedACL.PUBLIC_READ)
                .build();

        s3Client.putObject(putObjectRequest, RequestBody.fromInputStream(thumbInput, (long) thumbBytes.length)); // file.getSize() 대신 실제 썸네일 바이트 크기 사용

        thumbInput.close();
        thumbOutput.close();

        return s3Client.utilities().getUrl(builder -> builder.bucket(bucketName).key(thumbFileName)).toString();
    }


    /**
     * (기존 메소드 - 변경 없음)
     * 주어진 파일이 이미지 파일인지 확인합니다.
     * @param file 확인할 MultipartFile 객체
     * @return 이미지 파일이면 true, 그렇지 않으면 false
     */
    public boolean isImageFile(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            return false;
        }
        String contentType = file.getContentType();
        return contentType != null && contentType.startsWith("image/");
    }
}