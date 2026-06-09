package com.naotou.common.constant;

/**
 * 知识库相关常量
 */
public class KnowledgeConstants {

    /** 同步锁Redis前缀 */
    public static final String SYNC_LOCK_PREFIX = "naotou:sync:lock:";

    /** 默认分块大小 */
    public static final int DEFAULT_CHUNK_SIZE = 500;

    /** 默认分块重叠大小 */
    public static final int DEFAULT_CHUNK_OVERLAP = 50;

    /** 默认搜索TopK */
    public static final int DEFAULT_SEARCH_TOP_K = 5;

    /** 代码文件扩展名 */
    public static final String[] CODE_EXTENSIONS = {
            ".java", ".py", ".js", ".ts", ".jsx", ".tsx", ".go", ".rs",
            ".cpp", ".c", ".h", ".hpp", ".cs", ".rb", ".php", ".swift",
            ".kt", ".scala", ".vue", ".sql", ".xml", ".yaml", ".yml",
            ".json", ".toml", ".properties", ".gradle", ".sh", ".bash"
    };
}