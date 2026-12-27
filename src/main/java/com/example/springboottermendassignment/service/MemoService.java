package com.example.springboottermendassignment.service;

import com.example.springboottermendassignment.dto.CreateMemoRequest;
import com.example.springboottermendassignment.dto.MemoResponse;
import com.example.springboottermendassignment.entity.Memo;
import com.example.springboottermendassignment.exception.InvalidInputException;
import com.example.springboottermendassignment.repository.MemoRepository;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.Instant;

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

        MemoResponse response = new MemoResponse();
        response.setId(memo.getId());
        response.setTitle(memo.getTitle());
        response.setCreatedAt(memo.getCreatedAt());
        return response;
    }
}
