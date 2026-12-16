package com.monitorx.backend.service;

import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Profile;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import com.monitorx.backend.entity.MonitoredApi;
import com.monitorx.backend.repository.MonitoredApiRepository;

@Component
@Profile("!test")
public class AutomaticMonitoringScheduler {

    private static final Logger logger =
            LoggerFactory.getLogger(AutomaticMonitoringScheduler.class);

    private final MonitoredApiRepository apiRepository;
    private final MonitoringService monitoringService;

    public AutomaticMonitoringScheduler(
            MonitoredApiRepository apiRepository,
            MonitoringService monitoringService) {

        this.apiRepository = apiRepository;
        this.monitoringService = monitoringService;
    }

    // Automatically monitor APIs every 60 seconds
    @Scheduled(fixedRate = 60000)
    public void monitorAllApis() {

        logger.info("========== MONITORX SCHEDULER STARTED ==========");

        try {

            // @SQLRestriction automatically excludes deleted APIs
            List<MonitoredApi> apis = apiRepository.findAllWithOwner();

            logger.info("Active APIs Found: {}", apis.size());

            int successCount = 0;
            int failedCount = 0;
            int skippedCount = 0;

            for (MonitoredApi api : apis) {

                try {

                    // Additional safety check
                    if (api.isDeleted()) {

                        logger.info(
                                "Skipping Deleted API: {} | ID: {}",
                                api.getName(),
                                api.getId());

                        skippedCount++;
                        continue;
                    }

                    if (api.getOwner() == null
                            || api.getOwner().getEmail() == null
                            || api.getOwner().getEmail().isBlank()) {

                        logger.warn(
                                "Skipping API ID {}: Owner email unavailable.",
                                api.getId());

                        skippedCount++;
                        continue;
                    }

                    logger.info(
                            "Checking API: {} | ID: {} | URL: {}",
                            api.getName(),
                            api.getId(),
                            api.getUrl());

                    monitoringService.checkApi(api.getId());

                    successCount++;

                    logger.info(
                            "Successfully Monitored: {} | ID: {}",
                            api.getName(),
                            api.getId());

                } catch (Exception e) {

                    failedCount++;

                    logger.error(
                            "Monitoring Failed: {} | ID: {}",
                            api.getName(),
                            api.getId(),
                            e);
                }
            }

            logger.info(
                    "Scheduler Summary | Total: {} | Successful: {} | Failed: {} | Skipped: {}",
                    apis.size(),
                    successCount,
                    failedCount,
                    skippedCount);

        } catch (Exception e) {

            logger.error("MonitorX Scheduler execution failed.", e);
        }

        logger.info("========== MONITORX SCHEDULER COMPLETED ==========");
    }
}