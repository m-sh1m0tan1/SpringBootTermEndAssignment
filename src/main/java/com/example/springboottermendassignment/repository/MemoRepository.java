package com.example.springboottermendassignment.repository;

import com.example.springboottermendassignment.entity.Memo;
import com.example.springboottermendassignment.mapper.MemoMapper;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public class MemoRepository {
    private final MemoMapper memoMapper;

    public MemoRepository(MemoMapper memoMapper) {
        this.memoMapper = memoMapper;
    }

    public Memo selectMemoByIdAndOwnerId(Integer id, Integer ownerId) {
        return memoMapper.selectMemoByIdAndOwnerId(id, ownerId);
    }

    public List<Memo> selectMemosByOwnerId(Integer ownerId) {
        return memoMapper.selectMemosByOwnerId(ownerId);
    }

    public int insertMemo(Memo memo) {
        return memoMapper.insertMemo(memo);
    }

    public boolean deleteMemoByIdAndOwnerId(Integer id, Integer ownerId) {
        return memoMapper.deleteMemoByIdAndOwnerId(id, ownerId) == 1;
    }
}
