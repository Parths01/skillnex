package com.learnova.dto;

public class ChatResponse {
    private String reply;
    private boolean success;
    private String error;
    private String sourceMode;
    private String feedbackReceipt;
    private java.util.List<CurriculumCitation> sources = java.util.List.of();

    public ChatResponse() {}

    public ChatResponse(String reply, boolean success, String error) {
        this.reply = reply;
        this.success = success;
        this.error = error;
        this.sourceMode = "ai";
    }

    public String getReply() { return reply; }
    public void setReply(String reply) { this.reply = reply; }

    public boolean isSuccess() { return success; }
    public void setSuccess(boolean success) { this.success = success; }

    public String getError() { return error; }
    public void setError(String error) { this.error = error; }

    public String getFeedbackReceipt() { return feedbackReceipt; }
    public void setFeedbackReceipt(String feedbackReceipt) { this.feedbackReceipt = feedbackReceipt; }
    public String getSourceMode() { return sourceMode; }
    public void setSourceMode(String sourceMode) { this.sourceMode = sourceMode; }
    public java.util.List<CurriculumCitation> getSources() { return sources; }
    public void setSources(java.util.List<CurriculumCitation> sources) { this.sources = java.util.List.copyOf(sources); }
}
