package com.example.chat.security.service.impl;

import com.example.chat.dto.TaskDTO;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

@Slf4j
@Component
public class TaskCacheServiceImpl implements TaskCacheService {

    private final ObjectMapper objectMapper;

    TaskCacheServiceImpl(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    // GET / read response caching
    private ConcurrentHashMap<Integer, TaskDTO> cachedTaskResponses = new ConcurrentHashMap<>();
    private final int CACHE_TTL = 10;

    @Override
    public void cacheTaskDTO(String taskDTOString) {

        if (taskDTOString == null) {
            log.info("no String to convert to TaskDTO");
            return;
        }

        TaskDTO taskDTO = null;
        try {
            taskDTO = objectMapper.readValue(taskDTOString, TaskDTO.class);
        } catch (JsonProcessingException e) {
            log.warn("unable to generate Task DTO from {}", taskDTOString);
        }

        if (taskDTO == null || taskDTO.getId() == null) {
            log.info("no task DTO object or id. Unable to cache");
            return;
        }

        taskDTO.setTimeToLive(Instant.now());
        cachedTaskResponses.put(taskDTO.getId(), taskDTO);
        log.info("cached task with id " + taskDTO.getId());
    }

    @Override
    public Optional<TaskDTO> getCachedTaskDTO(String taskId) {
        TaskDTO cachedTaskDTO = cachedTaskResponses.get(Integer.valueOf(taskId));

        if (cachedTaskDTO == null)
            log.info("cache miss for task {}", taskId);
        else {
            if(Instant.now().isAfter(cachedTaskDTO.getTimeToLive().plusSeconds(CACHE_TTL))) {
                log.info("cache stale for task {}. Removing", taskId);
                cachedTaskResponses.remove(taskId);
                cachedTaskDTO = null;
            } else {
                log.info("cache hit for task {}", taskId);
                TaskDTO dto = new TaskDTO();
                dto.setId(cachedTaskDTO.getId());
                dto.setTitle(cachedTaskDTO.getTitle());
                return Optional.of(dto);
            }
        }

        return Optional.empty();
    }

}
