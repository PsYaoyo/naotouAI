package com.naotou.knowledge.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.naotou.knowledge.entity.KnowledgeBase;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface KnowledgeBaseMapper extends BaseMapper<KnowledgeBase> {
}