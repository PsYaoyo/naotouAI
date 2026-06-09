package com.naotou.knowledge.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.naotou.knowledge.entity.Document;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface DocumentMapper extends BaseMapper<Document> {
}