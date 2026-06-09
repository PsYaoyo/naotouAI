package com.naotou.knowledge.service;

import com.naotou.knowledge.entity.KnowledgeBase;

/**
 * 文档解析服务接口
 */
public interface DocumentParserService {

    /**
     * 解析文档内容
     * @param sourceType 来源类型: FILE, GIT, YUQUE, TENCENT_DOC
     * @param sourceUrl 来源URL或文件路径
     * @param configJson 知识库配置JSON
     * @return 解析后的纯文本内容
     */
    String parseContent(String sourceType, String sourceUrl, String configJson);

    /**
     * 同步知识库中的所有文档
     */
    void syncKnowledgeBase(KnowledgeBase kb);
}