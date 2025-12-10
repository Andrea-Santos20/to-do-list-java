package br.com.deadev.to_do_list.task;

import br.com.deadev.to_do_list.utils.Utils;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/tasks")
public class TaskController {

    private final ITaskRepository taskRepository;

    public TaskController(ITaskRepository taskRepository) {
        this.taskRepository = taskRepository;
    }

    // --------------------------
    // CREATE
    // --------------------------
    @PostMapping
    public ResponseEntity<?> create(@RequestBody TaskModel taskModel, HttpServletRequest request) {
        var idUser = request.getAttribute("idUser");
        taskModel.setIdUser((UUID) idUser);

        var currentDate = LocalDateTime.now();

        // Validação de datas
        if (currentDate.isAfter(taskModel.getStartAt()) ||
                currentDate.isAfter(taskModel.getEndAt())) {
            return ResponseEntity.badRequest().body("A data de início e fim deve ser maior que a atual.");
        }

        if (taskModel.getStartAt().isAfter(taskModel.getEndAt())) {
            return ResponseEntity.badRequest().body("A data de início deve ser menor que a de conclusão.");
        }

        var task = this.taskRepository.save(taskModel);
        return ResponseEntity.ok(task);
    }

    // --------------------------
    // LISTAR TODAS DO USUÁRIO
    // --------------------------
    @GetMapping
    public List<TaskModel> list(HttpServletRequest request) {
        var idUser = request.getAttribute("idUser");
        return taskRepository.findByIdUser((UUID) idUser);
    }

    // --------------------------
    // OBTER TAREFA POR ID
    // --------------------------
    @GetMapping("/{id}")
    public ResponseEntity<?> getById(@PathVariable UUID id, HttpServletRequest request) {
        var idUser = request.getAttribute("idUser");

        var task = taskRepository.findById(id);

        if (task.isEmpty()) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body("Tarefa não encontrada.");
        }

        // Impede acesso a tarefa de outro usuário
        if (!task.get().getIdUser().equals(idUser)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body("Acesso negado.");
        }

        return ResponseEntity.ok(task.get());
    }

    // --------------------------
    // UPDATE
    // --------------------------
    @PutMapping("/{id}")
    public ResponseEntity<String> update(@RequestBody TaskModel taskModel, HttpServletRequest request, @PathVariable UUID id) {

       var task = this.taskRepository.findById(id).orElse(null);

       if(task == null) {
           return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                   .body("Tarefa não encontrada.");
       }

       var idUser = request.getAttribute("idUser");

        if(!task.getIdUser().equals(idUser)){
           return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                   .body("Usuário não tem permissão para alterar essa tarefa.");
       }

        Utils.copyNonNullProperties(taskModel, task);
        var taskUpdated = this.taskRepository.save(task);
        return ResponseEntity.ok().body(String.valueOf(taskUpdated));
    }

    // --------------------------
    // DELETE
    // --------------------------
    @DeleteMapping("/{id}")
    public ResponseEntity<?> delete(@PathVariable UUID id, HttpServletRequest request) {
        var idUser = request.getAttribute("idUser");

        var task = taskRepository.findById(id);

        if (task.isEmpty()) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body("Tarefa não encontrada.");
        }

        if (!task.get().getIdUser().equals(idUser)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body("Acesso negado.");
        }

        taskRepository.delete(task.get());
        return ResponseEntity.ok("Tarefa removida com sucesso.");
    }
}
