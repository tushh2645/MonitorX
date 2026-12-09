package com.monitorx.backend.service;

import java.util.List;
import java.util.Set;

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

    // Only these APIs will be monitored
    private static final Set<Long> ENABLED_API_IDS = Set.of(2L, 4L);

    private final MonitoredApiRepository apiRepository;
    private final MonitoringService monitoringService;

    public AutomaticMonitoringScheduler(
            MonitoredApiRepository apiRepository,
            MonitoringService monitoringService) {

        this.apiRepository = apiRepository;
        this.monitoringService = monitoringService;
    }

    @Scheduled(fixedRate = 60000)
    public void monitorAllApis() {

        List<MonitoredApi> apis = apiRepository.findAllWithOwner();

        logger.info("========== MONITORX SCHEDULER STARTED ==========");
        logger.info("Total APIs Found: {}", apis.size());

        for (MonitoredApi api : apis) {

            try {

                if (!ENABLED_API_IDS.contains(api.getId())) {

                    logger.info(
                            "Skipping API: {} | ID: {}",
                            api.getName(),
                            api.getId());

                    continue;
                }

                if (api.getOwner() == null
                        || api.getOwner().getEmail() == null) {

                    logger.warn(
                            "Skipping API ID {}: Owner email unavailable.",
                            api.getId());

                    continue;
                }

                logger.info(
                        "Checking API: {} | ID: {} | URL: {}",
                        api.getName(),
                        api.getId(),
                        api.getUrl());

                monitoringService.checkApi(api.getId());

                logger.info(
                        "Successfully Monitored: {}",
                        api.getName());

            } catch (Exception e) {

                logger.error(
                        "Monitoring Failed: {}",
                        api.getName(),
                        e);
            }
        }

        logger.info("========== MONITORX SCHEDULER COMPLETED ==========");
    }
}