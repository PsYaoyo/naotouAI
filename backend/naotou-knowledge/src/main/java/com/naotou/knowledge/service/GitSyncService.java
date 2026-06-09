package com.naotou.knowledge.service;

import java.nio.file.Path;
import java.util.List;

/**
 * Git仓库同步服务接口
 */
public interface GitSyncService {

    /**
     * 克隆或拉取仓库到持久化目录（不删除）
     * @param repoUrl     Git仓库URL
     * @param accessToken 访问令牌
     * @param branch      分支名称
     * @param kbId        知识库ID（用作目录名）
     * @return 文件信息列表
     */
    List<GitFileInfo> cloneOrPull(String repoUrl, String accessToken, String branch, Long kbId);

    /**
     * 获取知识库的本地仓库路径
     */
    Path getRepoPath(Long kbId);

    /**
     * 删除知识库的本地仓库
     */
    void deleteRepo(Long kbId);

    /**
     * Git文件信息记录
     */
    record GitFileInfo(String path, String content) {}
}