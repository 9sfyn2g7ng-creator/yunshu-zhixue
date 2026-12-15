package com.yunshu.zhixue.modules.platform.file;

import com.yunshu.zhixue.common.api.ApiResponse;
import com.yunshu.zhixue.common.security.AuthPrincipal;
import com.yunshu.zhixue.modules.identity.dto.FileAssetResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@Tag(name = "文件")
@RestController
@RequestMapping("/api/v1/files")
@RequiredArgsConstructor
public class FileController {

    private final FileAssetService fileAssetService;

    @Operation(summary = "上传文件（头像 / 题目图片 / 导入文件）")
    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ApiResponse<FileAssetResponse>> upload(
            @AuthenticationPrincipal AuthPrincipal principal,
            @RequestParam("category") String category,
            @RequestPart("file") MultipartFile file) {
        FileAssetResponse response = fileAssetService.upload(principal, category, file);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok(response));
    }
}