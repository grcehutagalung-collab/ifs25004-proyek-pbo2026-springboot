package org.delcom.ifs25004springbootfreelanceflow.usecase;

import org.delcom.ifs25004springbootfreelanceflow.domain.Validator;
import org.delcom.ifs25004springbootfreelanceflow.domain.entity.Milestone;
import org.delcom.ifs25004springbootfreelanceflow.domain.entity.MilestoneDraft;
import org.delcom.ifs25004springbootfreelanceflow.domain.entity.Project;
import org.delcom.ifs25004springbootfreelanceflow.domain.exception.EntityNotFoundException;
import org.delcom.ifs25004springbootfreelanceflow.domain.repository.IMilestoneRepository;
import org.delcom.ifs25004springbootfreelanceflow.domain.repository.IProjectRepository;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public class ProjectUseCase {
    private final IProjectRepository projects;
    private final IMilestoneRepository milestones;

    public ProjectUseCase(IProjectRepository projects, IMilestoneRepository milestones) {
        this.projects = projects;
        this.milestones = milestones;
    }

    public Project create(Integer clientId, String title, String description, BigDecimal contractValue, LocalDate deadline) {
        return projects.save(new Project(null, Validator.required(clientId, "Klien"), Validator.notBlank(title, "Judul proyek"),
                description, Validator.positive(contractValue, "Nilai kontrak"), deadline));
    }

    public Project update(Integer id, String title, String description, BigDecimal contractValue, LocalDate deadline) {
        Project p = get(id);
        return projects.save(new Project(p.id(), p.clientId(), Validator.notBlank(title, "Judul proyek"),
                description, Validator.positive(contractValue, "Nilai kontrak"), deadline));
    }

    public void delete(Integer id) {
        get(id);
        projects.deleteById(id);
    }

    public Project get(Integer id) {
        return projects.findById(id).orElseThrow(() -> new EntityNotFoundException("Proyek", id));
    }

    public List<Project> listByClient(Integer clientId) { return projects.findByClientId(clientId); }

    public Milestone addMilestone(Integer projectId, String title, String steps, BigDecimal amount, LocalDate deadline, int hours) {
        get(projectId);
        return milestones.save(new Milestone(null, projectId, Validator.notBlank(title, "Judul milestone"), steps,
                Validator.positive(amount, "Nilai milestone"), deadline, false, Math.max(hours, 0)));
    }

    public Milestone toggleMilestone(Integer milestoneId) {
        Milestone m = milestones.findById(milestoneId).orElseThrow(() -> new EntityNotFoundException("Milestone", milestoneId));
        return milestones.save(new Milestone(m.id(), m.projectId(), m.title(), m.steps(), m.amount(), m.deadline(), !m.done(), m.estimatedHours()));
    }

    public void deleteMilestone(Integer milestoneId) {
        milestones.findById(milestoneId).orElseThrow(() -> new EntityNotFoundException("Milestone", milestoneId));
        milestones.deleteById(milestoneId);
    }

    public List<Milestone> milestones(Integer projectId) { return milestones.findByProjectId(projectId); }

    /** Persentase milestone selesai (0 jika belum ada milestone). */
    public int progress(Integer projectId) {
        List<Milestone> all = milestones.findByProjectId(projectId);
        if (all.isEmpty()) return 0;
        return (int) (all.stream().filter(Milestone::done).count() * 100 / all.size());
    }

    /** Menyimpan hasil AI (setelah preview) sebagai milestone proyek. */
    public List<Milestone> applyDrafts(Integer projectId, List<MilestoneDraft> drafts) {
        Project p = get(projectId);
        return drafts.stream()
                .map(d -> milestones.save(new Milestone(null, projectId, d.title(), d.steps(), d.suggestedAmount(),
                        p.deadline(), false, d.estimatedHours())))
                .toList();
    }
}
