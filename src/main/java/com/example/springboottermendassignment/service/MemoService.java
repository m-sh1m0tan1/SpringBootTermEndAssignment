package com.example.springboottermendassignment.service;

import com.example.springboottermendassignment.dto.CreateMemoRequest;
import com.example.springboottermendassignment.dto.MemoDetailResponse;
import com.example.springboottermendassignment.dto.MemoResponse;
import com.example.springboottermendassignment.entity.Memo;
import com.example.springboottermendassignment.exception.InvalidInputException;
import com.example.springboottermendassignment.exception.MemoNotFoundException;
import com.example.springboottermendassignment.repository.MemoRepository;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Service
public class MemoService {
    private final MemoRepository memoRepository;
    private final Clock clock;

    public MemoService(MemoRepository memoRepository, Clock clock) {
        this.memoRepository = memoRepository;
        this.clock = clock;
    }

    public MemoResponse insertMemo(int ownerId, CreateMemoRequest request) {
        if (request == null) {
           throw new InvalidInputException("リクエストが不正です");
        }

        String title = request.getTitle() == null ||
            request.getTitle().isBlank() ?
            "" : request.getTitle();

        String text = request.getText() == null ||
            request.getText().isBlank() ?
            "" : request.getText();

        if (title.isBlank() && text.isBlank()) {
            throw new InvalidInputException("タイトルと本文が空です");
        }

        if (title.length() > 100) {
            throw new InvalidInputException("タイトルが長すぎます");
        }

        if (text.length() > 10000) {
            throw new InvalidInputException("本文が長すぎます");
        }

        if (title.isBlank()) {
            title = "無題";
        }

        Memo memo = new Memo();
        memo.setOwnerId(ownerId);
        memo.setTitle(title);
        memo.setMemoText(text);
        memo.setCreatedAt(Instant.now(clock));

        memoRepository.insertMemo(memo);

        return setMemoResponseByMemo(memo);
    }

    public MemoDetailResponse selectMemoByIdAndOwnerId(int memoId, int ownerId) {
        Memo memo = memoRepository.selectMemoByIdAndOwnerId(memoId, ownerId);
        if (memo == null) {
            throw new MemoNotFoundException("メモが見つかりません");
        }

        return setMemoDetailResponseByMemo(memo);
    }

    public List<MemoResponse> selectMemosByOwnerId(int ownerId) {
        List<Memo> memoList = memoRepository.selectMemosByOwnerId(ownerId);
        List<MemoResponse> responseList = new ArrayList<>();
        for (Memo memo : memoList) {
            responseList.add(setMemoResponseByMemo(memo));
        }
        return responseList;
    }

    public void deleteMemoByIdAndOwnerId(int memoId, int ownerId) {
        if (!memoRepository.deleteMemoByIdAndOwnerId(memoId, ownerId)) {
            throw new MemoNotFoundException("メモが見つかりません");
        }
    }

    private MemoResponse setMemoResponseByMemo(Memo memo) {
        MemoResponse response = new MemoResponse();
        response.setId(memo.getId());
        response.setTitle(memo.getTitle());
        response.setCreatedAt(memo.getCreatedAt());
        return response;
    }

    private MemoDetailResponse setMemoDetailResponseByMemo(Memo memo) {
        MemoDetailResponse response = new MemoDetailResponse();
        response.setId(memo.getId());
        response.setTitle(memo.getTitle());
        response.setText(memo.getMemoText());
        response.setCreatedAt(memo.getCreatedAt());
        return response;
    }
}
