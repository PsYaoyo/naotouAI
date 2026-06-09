package com.naotou.common.enums;

import lombok.Getter;

/**
 * 文档来源类型枚举
 */
@Getter
public enum SourceTypeEnum {

    FILE("FILE", "本地文件"),
    YUQUE("YUQUE", "语雀文档"),
    TENCENT_DOC("TENCENT_DOC", "腾讯文档"),
    GIT("GIT", "Git仓库");

    private final String code;
    private final String desc;

    SourceTypeEnum(String code, String desc) {
        this.code = code;
        this.desc = desc;
    }

    public static SourceTypeEnum fromCode(String code) {
        for (SourceTypeEnum e : values()) {
            if (e.code.equalsIgnoreCase(code)) return e;
        }
        throw new IllegalArgumentException("未知来源类型: " + code);
    }
}