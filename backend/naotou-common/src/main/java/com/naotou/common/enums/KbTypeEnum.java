package com.naotou.common.enums;

import lombok.Getter;

/**
 * 知识库类型枚举
 */
@Getter
public enum KbTypeEnum {

    CODE("CODE", "代码知识库"),
    DOCUMENT("DOCUMENT", "文档知识库");

    private final String code;
    private final String desc;

    KbTypeEnum(String code, String desc) {
        this.code = code;
        this.desc = desc;
    }

    public static KbTypeEnum fromCode(String code) {
        for (KbTypeEnum e : values()) {
            if (e.code.equalsIgnoreCase(code)) return e;
        }
        throw new IllegalArgumentException("未知知识库类型: " + code);
    }
}