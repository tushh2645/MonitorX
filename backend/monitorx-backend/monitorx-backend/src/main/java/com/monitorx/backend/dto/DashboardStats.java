package com.monitorx.backend.dto;

public class DashboardStats {

    private long totalApis;
    private long activeApis;
    private long downApis;
    private long timeoutCount;
    private long errorCount;
    private long totalChecks;
    private Double averageResponseTime;

    public DashboardStats() {
    }

    public DashboardStats(
            long totalApis,
            long activeApis,
            long downApis,
            long timeoutCount,
            long errorCount,
            long totalChecks,
            Double averageResponseTime) {

        this.totalApis = totalApis;
        this.activeApis = activeApis;
        this.downApis = downApis;
        this.timeoutCount = timeoutCount;
        this.errorCount = errorCount;
        this.totalChecks = totalChecks;
        this.averageResponseTime = averageResponseTime;
    }

    public long getTotalApis() {
        return totalApis;
    }

    public void setTotalApis(long totalApis) {
        this.totalApis = totalApis;
    }

    public long getActiveApis() {
        return activeApis;
    }

    public void setActiveApis(long activeApis) {
        this.activeApis = activeApis;
    }

    public long getDownApis() {
        return downApis;
    }

    public void setDownApis(long downApis) {
        this.downApis = downApis;
    }

    public long getTimeoutCount() {
        return timeoutCount;
    }

    public void setTimeoutCount(long timeoutCount) {
        this.timeoutCount = timeoutCount;
    }

    public long getErrorCount() {
        return errorCount;
    }

    public void setErrorCount(long errorCount) {
        this.errorCount = errorCount;
    }

    public long getTotalChecks() {
        return totalChecks;
    }

    public void setTotalChecks(long totalChecks) {
        this.totalChecks = totalChecks;
    }

    public Double getAverageResponseTime() {
        return averageResponseTime;
    }

    public void setAverageResponseTime(Double averageResponseTime) {
        this.averageResponseTime = averageResponseTime;
    }
}