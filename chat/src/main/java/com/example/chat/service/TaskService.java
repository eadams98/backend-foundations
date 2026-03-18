package com.example.chat.service;

import com.example.chat.dto.PageResponse;
import com.example.chat.dto.TaskDTO;
import org.springframework.data.domain.Pageable;

public interface TaskService {

    public PageResponse<TaskDTO> getTasksByTitle(String title, Pageable pageable);

    public PageResponse<TaskDTO> getTasks(Pageable pageable);

    public TaskDTO findTaskById(Integer id);

    public TaskDTO createTask(TaskDTO taskDTO);

}
