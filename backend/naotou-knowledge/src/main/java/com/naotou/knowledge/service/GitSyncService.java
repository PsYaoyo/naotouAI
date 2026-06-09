package com.naotou.knowledge.service;

import java.util.List;

/**
 * Git仓库同步服务接口
 */
public interface GitSyncService {

    /**
     * 克隆仓库并列出所有代码文件信息
     *
     * @param repoUrl     Git仓库URL
     * @param accessToken 访问令牌（可选，用于私有仓库）
     * @return 文件信息列表
     */
    List<GitFileInfo> cloneAndListFiles(String repoUrl, String accessToken);

    /**
     * Git文件信息记录
     */
    record GitFileInfo(String path, String content) {}
}