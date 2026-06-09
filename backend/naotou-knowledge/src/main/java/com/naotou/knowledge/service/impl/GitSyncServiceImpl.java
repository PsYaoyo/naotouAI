package com.naotou.knowledge.service.impl;

import com.naotou.common.constant.KnowledgeConstants;
import com.naotou.knowledge.service.GitSyncService;
import lombok.extern.slf4j.Slf4j;
import org.eclipse.jgit.api.Git;
import org.eclipse.jgit.transport.UsernamePasswordCredentialsProvider;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

@Slf4j
@Service
public class GitSyncServiceImpl implements GitSyncService {

    @Override
    public List<GitFileInfo> cloneAndListFiles(String repoUrl, String accessToken) {
        Path tempDir = null;
        try {
            tempDir = Files.createTempDirectory("naotou-git-sync-");
            log.info("开始克隆仓库: repoUrl={}, tempDir={}", repoUrl, tempDir);

            var cloneCommand = Git.cloneRepository()
                    .setURI(repoUrl)
                    .setDirectory(tempDir.toFile())
                    .setDepth(1);

            // 如果提供了Token, 使用认证信息
            if (accessToken != null && !accessToken.isBlank()) {
                cloneCommand.setCredentialsProvider(
                        new UsernamePasswordCredentialsProvider(accessToken, ""));
            }

            try (Git git = cloneCommand.call()) {
                log.info("仓库克隆成功: repoUrl={}", repoUrl);
            }

            // 遍历文件树，过滤代码文件
            List<GitFileInfo> files = new ArrayList<>();
            Path finalTempDir = tempDir;
            Files.walk(tempDir)
                    .filter(Files::isRegularFile)
                    .filter(this::isCodeFile)
                    .filter(path -> !isBinaryFile(path))
                    .forEach(path -> {
                        try {
                            String content = Files.readString(path, StandardCharsets.UTF_8);
                            String relativePath = finalTempDir.relativize(path).toString();
                            files.add(new GitFileInfo(relativePath, content));
                        } catch (IOException e) {
                            log.warn("读取文件失败, 跳过: {}", path, e);
                        }
                    });

            log.info("仓库文件扫描完成: repoUrl={}, codeFiles={}", repoUrl, files.size());
            return files;
        } catch (Exception e) {
            log.error("Git仓库克隆/扫描失败: {}", repoUrl, e);
            return List.of();
        } finally {
            if (tempDir != null) {
                try {
                    deleteDirectory(tempDir);
                } catch (IOException e) {
                    log.warn("清理临时目录失败: {}", tempDir, e);
                }
            }
        }
    }

    /**
     * 判断是否为代码文件
     */
    private boolean isCodeFile(Path path) {
        String fileName = path.getFileName().toString().toLowerCase();
        for (String ext : KnowledgeConstants.CODE_EXTENSIONS) {
            if (fileName.endsWith(ext)) {
                return true;
            }
        }
        return false;
    }

    /**
     * 简单判断是否为二进制文件（通过检查文件前几个字节）
     */
    private boolean isBinaryFile(Path path) {
        try {
            byte[] bytes = Files.readAllBytes(path);
            if (bytes.length == 0) {
                return true;
            }
            // 检查前512字节中是否包含null字节
            int checkLen = Math.min(bytes.length, 512);
            for (int i = 0; i < checkLen; i++) {
                if (bytes[i] == 0) {
                    return true;
                }
            }
            return false;
        } catch (IOException e) {
            return true;
        }
    }

    /**
     * 递归删除临时目录
     */
    private void deleteDirectory(Path path) throws IOException {
        if (Files.isDirectory(path)) {
            try (var entries = Files.list(path)) {
                for (Path entry : entries.collect(Collectors.toList())) {
                    deleteDirectory(entry);
                }
            }
        }
        Files.deleteIfExists(path);
    }
}