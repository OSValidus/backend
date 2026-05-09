package com.practicando.app1.dto;

import com.fasterxml.jackson.annotation.JsonInclude;

@JsonInclude(JsonInclude.Include.NON_NULL)
public class AgentResponse {
    private String answer;
    private String audioUrl;

    public AgentResponse(String answer) {
        this.answer = answer;
    }

    public AgentResponse(String answer, String audioUrl) {
        this.answer = answer;
        this.audioUrl = audioUrl;
    }

    // Getters
    public String getAnswer() { return answer; }
    public String getAudioUrl() { return audioUrl; }
}