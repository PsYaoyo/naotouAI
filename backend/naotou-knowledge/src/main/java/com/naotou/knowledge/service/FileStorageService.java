package com.naotou.knowledge.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.*;
import java.util.UUID;

/**
 * 文件存储服务
 * 文件命名: UUID.{ext}（上传时） → 同步读取时从 sourceUrl 获取路径
 */
@Service
public class FileStorageService {

    private final Path storagePath;

    public FileStorageService(@Value("${naotou.knowledge.storage-path:./knowledgeDoc}") String path) {
        this.storagePath = Paths.get(path).toAbsolutePath().normalize();
        try {
            Files.createDirectories(this.storagePath);
        } catch (IOException e) {
            throw new RuntimeException("无法创建文件存储目录: " + this.storagePath, e);
        }
    }

    /**
     * 存储上传文件
     * @param file 上传的文件
     * @return 文件的绝对路径
     */
    public String store(MultipartFile file) {
        String ext = getExtension(file.getOriginalFilename());
        String storedName = UUID.randomUUID().toString().replace("-", "")
                + (ext.isEmpty() ? "" : "." + ext);
        Path targetPath = storagePath.resolve(storedName);

        try {
            Files.copy(file.getInputStream(), targetPath, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) {
            throw new RuntimeException("文件存储失败: " + storedName, e);
        }

        return targetPath.toString();
    }

    /**
     * 根据文件路径删除文件
     */
    public void deleteByPath(String filePath) {
        if (filePath == null) return;
        try {
            Files.deleteIfExists(Path.of(filePath));
        } catch (IOException e) {
            // 文件不存在不报错
        }
    }

    /**
     * 读取文件内容
     */
    public byte[] read(String filePath) {
        if (filePath == null) return null;
        try {
            return Files.readAllBytes(Path.of(filePath));
        } catch (IOException e) {
            return null;
        }
    }

    public String getStoragePath() {
        return storagePath.toString();
    }

    private String getExtension(String filename) {
        if (filename == null || !filename.contains(".")) return "";
        return filename.substring(filename.lastIndexOf('.') + 1).toLowerCase();
    }
}