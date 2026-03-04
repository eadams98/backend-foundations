package com.example.chat.service.impl;

import com.example.chat.dto.TaskDTO;
import com.example.chat.entity.Task;
import com.example.chat.repository.TaskRepository;
import com.example.chat.service.TaskService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.Optional;

@Service
public class TaskServiceImpl implements TaskService {

    private final TaskRepository taskRepository;

    public TaskServiceImpl(TaskRepository taskRepository) {
        this.taskRepository = taskRepository;
    }

    @Override
    public TaskDTO findTaskById(Integer id) {
        Optional<Task> taskOpt = taskRepository.findById(id);
        TaskDTO taskDTO = new TaskDTO();

        if (taskOpt.isPresent()) {
            Task task = taskOpt.get();
            taskDTO.setId(task.getId());
            taskDTO.setTitle(task.getTitle());
        }
        return taskDTO;
    }

    @Override
    public TaskDTO createTask(TaskDTO taskDTO) {
        Task task = new Task();
        task.setTitle(taskDTO.getTitle());
        task = taskRepository.save(task);
        taskDTO.setId(task.getId());
        return taskDTO;
    }
}
