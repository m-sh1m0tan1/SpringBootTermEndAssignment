package com.example.springboottermendassignment.controller;

import com.example.springboottermendassignment.auth.CustomUserDetails;
import com.example.springboottermendassignment.dto.CreateMemoRequest;
import com.example.springboottermendassignment.dto.MemoDetailResponse;
import com.example.springboottermendassignment.dto.MemoResponse;
import com.example.springboottermendassignment.service.MemoService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/memos")
public class MemoController {
    private final MemoService memoService;

    public MemoController(MemoService memoService) {
        this.memoService = memoService;
    }

    @PostMapping
    public ResponseEntity<MemoResponse> insertMemo(
        @AuthenticationPrincipal CustomUserDetails currentUser,
        @RequestBody CreateMemoRequest request) {
        MemoResponse response = memoService.insertMemo(currentUser.getId(), request);
        return new ResponseEntity<>(response, HttpStatus.CREATED); // 201
    }

    @GetMapping("/{id}")
    public ResponseEntity<MemoDetailResponse> selectMemoByIdAndOwnerId(
        @PathVariable Integer id,
        @AuthenticationPrincipal CustomUserDetails currentUser) {
        MemoDetailResponse response = memoService.selectMemoByIdAndOwnerId(id, currentUser.getId());
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    @GetMapping
    public ResponseEntity<List<MemoResponse>> selectMemosByOwnerId(
        @AuthenticationPrincipal CustomUserDetails currentUser
    ) {
        List<MemoResponse> memoList = memoService.selectMemosByOwnerId(currentUser.getId());
        return new ResponseEntity<>(memoList, HttpStatus.OK);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteMemoByIdAndOwnerId(
        @PathVariable Integer id,
        @AuthenticationPrincipal CustomUserDetails currentUser) {
        memoService.deleteMemoByIdAndOwnerId(id, currentUser.getId());
        return new ResponseEntity<>(HttpStatus.NO_CONTENT);
    }

}
