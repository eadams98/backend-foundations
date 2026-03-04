package com.example.chat.service;

import com.example.chat.dto.TaskDTO;

public interface TaskService {

    public TaskDTO findTaskById(Integer id);

    public TaskDTO createTask(TaskDTO taskDTO);

}
