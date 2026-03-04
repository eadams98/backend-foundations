package com.example.chat.security.service.impl;

import com.example.chat.dto.TaskDTO;

import java.util.Map;
import java.util.Optional;

public interface TaskCacheService {

    public void cacheTaskDTO(String taskDTOString);

    public Optional<TaskDTO> getCachedTaskDTO(String taskId);

}
