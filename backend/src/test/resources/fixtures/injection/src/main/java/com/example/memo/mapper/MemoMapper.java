package com.example.memo.mapper;

import java.util.List;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface MemoMapper {

    @Select("SELECT body FROM memos ORDER BY id DESC")
    List<String> findAll();

    @Insert("INSERT INTO memos (body) VALUES (#{body})")
    void insert(String body);
}
