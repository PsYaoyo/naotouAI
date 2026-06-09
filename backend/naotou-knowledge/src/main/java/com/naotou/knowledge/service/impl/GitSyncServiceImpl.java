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
    public List<GitFileInfo> cloneOrPull(String repoUrl, String accessToken, String branch, Long kbId) {
        Path repoDir = getRepoPath(kbId);
        String branchName = (branch != null && !branch.isBlank()) ? branch : "master";

        try {
            if (Files.exists(repoDir.resolve(".git"))) {
                // 已存在 → git pull
                log.info("仓库已存在，执行 pull: kbId={}, dir={}", kbId, repoDir);
                try (Git git = Git.open(repoDir.toFile())) {
                    git.pull()
                            .setRemoteBranchName(branchName)
                            .setCredentialsProvider(buildCredentials(accessToken))
                            .call();
                }
            } else {
                // 不存在 → git clone
                log.info("开始克隆仓库: kbId={}, url={}, branch={}", kbId, repoUrl, branchName);
                Files.createDirectories(repoDir);
                try (Git git = Git.cloneRepository()
                        .setURI(repoUrl)
                        .setDirectory(repoDir.toFile())
                        .setBranch(branchName)
                        .setCredentialsProvider(buildCredentials(accessToken))
                        .setDepth(1)
                        .call()) {
                    log.info("仓库克隆成功: kbId={}", kbId);
                }
            }

            // 遍历收集代码文件
            List<GitFileInfo> files = new ArrayList<>();
            Files.walk(repoDir)
                    .filter(Files::isRegularFile)
                    .filter(p -> !p.startsWith(repoDir.resolve(".git")))
                    .filter(this::isCodeFile)
                    .filter(p -> !isBinaryFile(p))
                    .forEach(path -> {
                        try {
                            String content = Files.readString(path, StandardCharsets.UTF_8);
                            String relativePath = repoDir.relativize(path).toString();
                            files.add(new GitFileInfo(relativePath, content));
                        } catch (IOException e) {
                            log.warn("读取文件失败: {}", path, e);
                        }
                    });

            log.info("仓库文件扫描完成: kbId={}, codeFiles={}", kbId, files.size());
            return files;
        } catch (Exception e) {
            log.error("Git操作失败: kbId={}, url={}", kbId, repoUrl, e);
            return List.of();
        }
    }

    @Override
    public Path getRepoPath(Long kbId) {
        return baseDir.resolve("repo-" + kbId);
    }

    @Override
    public void deleteRepo(Long kbId) {
        Path repoDir = getRepoPath(kbId);
        if (!Files.exists(repoDir)) return;
        for (int i = 0; i < 3; i++) {
            try {
                Files.walk(repoDir)
                        .sorted(Comparator.reverseOrder())
                        .forEach(p -> {
                            try { Files.deleteIfExists(p); }
                            catch (IOException ignored) { }
                        });
                Files.deleteIfExists(repoDir);
                log.info("Git仓库已删除: kbId={}", kbId);
                break;
            } catch (IOException e) {
                if (i < 2) {
                    System.gc();
                    try { Thread.sleep(500); } catch (InterruptedException ignored) { }
                } else {
                    log.warn("删除Git仓库失败: kbId={}", kbId);
                }
            }
        }
    }

    private UsernamePasswordCredentialsProvider buildCredentials(String token) {
        if (token != null && !token.isBlank()) {
            return new UsernamePasswordCredentialsProvider("oauth2", token);
        }
        return null;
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
}