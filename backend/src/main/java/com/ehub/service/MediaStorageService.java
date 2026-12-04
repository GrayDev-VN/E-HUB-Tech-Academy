package com.ehub.service;

import org.springframework.web.multipart.MultipartFile;

public interface MediaStorageService {                     // Chỉ khai báo "lưu/xóa file theo key", không biết MinIO

    void upload(String objectKey, MultipartFile file);     // Lỗi thi ném BaseException(MEDIA_UPLOAD_FAILED)

    void deleteQuietly(String objectKey);                  // Xóa bù: lỗi chỉ ghi log, không ném
}