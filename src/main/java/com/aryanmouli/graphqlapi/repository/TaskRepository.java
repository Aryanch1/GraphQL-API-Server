package com.aryanmouli.graphqlapi.repository;

import com.aryanmouli.graphqlapi.model.Task;
import com.aryanmouli.graphqlapi.model.TaskStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.Collection;
import java.util.List;

public interface TaskRepository extends JpaRepository<Task, Long>, JpaSpecificationExecutor<Task> {

    /** One query for the tasks of many projects - the heart of the Project.tasks batch loader. */
    List<Task> findByProjectIdInOrderByIdAsc(Collection<Long> projectIds);

    /** One query for the tasks of many assignees - the heart of the User.tasks batch loader. */
    List<Task> findByAssigneeIdInOrderByIdAsc(Collection<Long> assigneeIds);

    void deleteByProjectId(Long projectId);

    long countByStatus(TaskStatus status);

    long countByStatusNot(TaskStatus status);

    @Query("select count(t) from Task t where t.dueDate < :today and t.status <> :done")
    long countOverdue(@Param("today") LocalDate today, @Param("done") TaskStatus done);
}
