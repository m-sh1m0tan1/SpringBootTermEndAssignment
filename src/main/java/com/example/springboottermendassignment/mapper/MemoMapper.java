package com.example.springboottermendassignment.mapper;

import com.example.springboottermendassignment.entity.Memo;
import org.apache.ibatis.annotations.*;

import java.util.List;

@Mapper
public interface MemoMapper {

    @Select("SELECT * FROM memos WHERE id = #{id} AND owner_id = #{ownerId}")
    Memo selectMemoByIdAndOwnerId(Integer id, Integer ownerId);

    @Select("SELECT * FROM memos WHERE owner_id = #{ownerId} ORDER BY created_at DESC")
    List<Memo> selectMemosByOwnerId(Integer ownerId);

    @Insert("INSERT INTO memos (owner_id, title, memo_text, created_at) VALUES (#{ownerId}, #{title}, #{memoText}, #{createdAt})")
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insertMemo(Memo memo);

    @Delete("DELETE FROM memos WHERE id = #{id} AND owner_id = #{ownerId}")
    int deleteMemoByIdAndOwnerId(Integer id, Integer ownerId);

}
