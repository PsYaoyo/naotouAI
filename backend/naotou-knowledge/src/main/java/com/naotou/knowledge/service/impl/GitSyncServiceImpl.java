package com.naotou.knowledge.service.impl;

import com.naotou.common.constant.KnowledgeConstants;
import com.naotou.knowledge.service.GitSyncService;
import lombok.extern.slf4j.Slf4j;
import org.eclipse.jgit.api.Git;
import org.eclipse.jgit.transport.UsernamePasswordCredentialsProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

@Slf4j
@Service
public class GitSyncServiceImpl implements GitSyncService {

    private final Path baseDir;

    public GitSyncServiceImpl(@Value("${naotou.knowledge.git-storage-path:./knowledgeGit}") String path) {
        this.baseDir = Paths.get(path).toAbsolutePath().normalize();
        try {
            Files.createDirectories(this.baseDir);
        } catch (IOException e) {
            throw new RuntimeException("无法创建Git存储目录: " + this.baseDir, e);
        }
    }

    @Override
    public List<GitFileInfo> cloneAndListFiles(String repoUrl, String accessToken, String branch) {
        String repoName = extractRepoName(repoUrl);
        Path repoDir = baseDir.resolve(repoName + "-" + System.currentTimeMillis());
        Git git = null;

        try {
            Files.createDirectories(repoDir);
            String branchName = (branch != null && !branch.isBlank()) ? branch : "master";
            log.info("开始克隆仓库: repoUrl={}, branch={}, dir={}", repoUrl, branchName, repoDir);

            var cloneCommand = Git.cloneRepository()
                    .setURI(repoUrl)
                    .setDirectory(repoDir.toFile())
                    .setBranch(branchName)
                    .setDepth(1)
                    .setCloneAllBranches(false);

            if (accessToken != null && !accessToken.isBlank()) {
                cloneCommand.setCredentialsProvider(
                        new UsernamePasswordCredentialsProvider(accessToken, ""));
            }

            git = cloneCommand.call();
            log.info("仓库克隆成功: repoUrl={}, branch={}", repoUrl,
                    git.getRepository().getBranch());

            // 统计所有文件
            long totalFiles = Files.walk(repoDir)
                    .filter(Files::isRegularFile)
                    .filter(p -> !p.startsWith(repoDir.resolve(".git")))
                    .count();
            log.info("仓库文件总数(不含.git): {}", totalFiles);

            // 遍历文件树，过滤代码文件
            List<GitFileInfo> files = new ArrayList<>();
            Files.walk(repoDir)
                    .filter(Files::isRegularFile)
                    .filter(p -> !p.startsWith(repoDir.resolve(".git")))
                    .forEach(path -> {
                        if (isCodeFile(path) && !isBinaryFile(path)) {
                            try {
                                String content = Files.readString(path, StandardCharsets.UTF_8);
                                String relativePath = repoDir.relativize(path).toString();
                                files.add(new GitFileInfo(relativePath, content));
                            } catch (IOException e) {
                                log.warn("读取文件失败: {}", path, e);
                            }
                        }
                    });

            log.info("仓库文件扫描完成: repoUrl={}, totalFiles={}, codeFiles={}",
                    repoUrl, totalFiles, files.size());
            return files;
        } catch (Exception e) {
            log.error("Git仓库克隆/扫描失败: repoUrl={}, error={}", repoUrl, e.getMessage(), e);
            return List.of();
        } finally {
            if (git != null) {
                git.close();
            }
            cleanupDir(repoDir);
        }
    }

    private void cleanupDir(Path dir) {
        if (dir == null || !Files.exists(dir)) return;
        for (int i = 0; i < 3; i++) {
            try {
                Files.walk(dir)
                        .sorted(Comparator.reverseOrder())
                        .forEach(p -> {
                            try { Files.deleteIfExists(p); }
                            catch (IOException ignored) { }
                        });
                // 确保根目录也被删除
                Files.deleteIfExists(dir);
                break;
            } catch (IOException e) {
                if (i < 2) {
                    System.gc();
                    try { Thread.sleep(500); } catch (InterruptedException ignored) { }
                } else {
                    log.warn("清理Git目录失败(已重试3次): {}", dir);
                }
            }
        }
    }

    private String extractRepoName(String url) {
        if (url == null) return "repo";
        String name = url.substring(url.lastIndexOf('/') + 1);
        if (name.endsWith(".git")) name = name.substring(0, name.length() - 4);
        return name.replaceAll("[^a-zA-Z0-9_\\-.]", "_");
    }

    private boolean isCodeFile(Path path) {
        String fileName = path.getFileName().toString().toLowerCase();
        for (String ext : KnowledgeConstants.CODE_EXTENSIONS) {
            if (fileName.endsWith(ext)) return true;
        }
        return false;
    }

    private boolean isBinaryFile(Path path) {
        try {
            byte[] bytes = Files.readAllBytes(path);
            if (bytes.length == 0) return true;
            int checkLen = Math.min(bytes.length, 512);
            for (int i = 0; i < checkLen; i++) {
                if (bytes[i] == 0) return true;
            }
            return false;
        } catch (IOException e) {
            return true;
        }
    }

    private void deleteRecursively(Path path) throws IOException {
        if (!Files.exists(path)) return;
        Files.walk(path)
                .sorted(Comparator.reverseOrder())
                .forEach(p -> {
                    try { Files.deleteIfExists(p); }
                    catch (IOException ignored) { }
                });
    }
}