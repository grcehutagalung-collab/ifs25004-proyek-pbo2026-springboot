package org.delcom.ifs25004springbootfreelanceflow.usecase;

import static org.delcom.ifs25004springbootfreelanceflow.TestSupport.*;
import static org.junit.jupiter.api.Assertions.*;

import org.delcom.ifs25004springbootfreelanceflow.adapter.repository.InMemoryRepositories;
import org.delcom.ifs25004springbootfreelanceflow.domain.entity.*;
import org.delcom.ifs25004springbootfreelanceflow.domain.exception.EntityNotFoundException;
import org.delcom.ifs25004springbootfreelanceflow.domain.exception.ValidationException;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class ClientProjectUseCaseTest {
    private ClientUseCase clients;
    private ProjectUseCase projects;

    @BeforeEach void setUp() {
        clients = new ClientUseCase(new InMemoryRepositories.Clients());
        projects = new ProjectUseCase(new InMemoryRepositories.Projects(), new InMemoryRepositories.Milestones());
    }

    @Test void clientCrud() {
        Client c = clients.create(1, " PT Maju ", "0812", "Maju Jaya");
        assertEquals("PT Maju", c.name());
        assertThrows(ValidationException.class, () -> clients.create(null, "X", null, null));
        assertThrows(ValidationException.class, () -> clients.create(1, " ", null, null));
        assertEquals("Baru", clients.update(c.id(), "Baru", "1", "Org").name());
        assertThrows(ValidationException.class, () -> clients.update(c.id(), "", null, null));
        assertThrows(EntityNotFoundException.class, () -> clients.update(99, "X", null, null));
        assertEquals("Baru", clients.get(c.id()).name());
        clients.delete(c.id());
        assertThrows(EntityNotFoundException.class, () -> clients.delete(c.id()));
    }

    @Test void clientListSearch() {
        clients.create(1, "Andi", null, "Toko Sinar");
        clients.create(1, "Budi", null, null);
        clients.create(2, "Milik Lain", null, null);
        assertEquals(2, clients.list(1, null).size());
        assertEquals(2, clients.list(1, "  ").size());
        assertEquals("Budi", clients.list(1, "").get(0).name());
        assertEquals(1, clients.list(1, "andi").size());
        assertEquals(1, clients.list(1, "SINAR").size());
        assertEquals(0, clients.list(1, "zzz").size());
    }

    @Test void projectCrud() {
        Project p = projects.create(1, " Web Toko ", "desc", bd("5000000"), TODAY.plusDays(30));
        assertEquals("Web Toko", p.title());
        assertThrows(ValidationException.class, () -> projects.create(null, "X", null, bd("1"), null));
        assertThrows(ValidationException.class, () -> projects.create(1, "", null, bd("1"), null));
        assertThrows(ValidationException.class, () -> projects.create(1, "X", null, bd("0"), null));
        assertEquals("Baru", projects.update(p.id(), "Baru", null, bd("6000000"), null).title());
        assertThrows(ValidationException.class, () -> projects.update(p.id(), "", null, bd("1"), null));
        assertThrows(EntityNotFoundException.class, () -> projects.update(99, "X", null, bd("1"), null));
        assertEquals(1, projects.listByClient(1).size());
        assertEquals(0, projects.listByClient(2).size());
        assertEquals("Baru", projects.get(p.id()).title());
        projects.delete(p.id());
        assertThrows(EntityNotFoundException.class, () -> projects.delete(p.id()));
    }

    @Test void milestonesAndProgress() {
        Project p = projects.create(1, "Web", null, bd("1000"), TODAY.plusDays(10));
        assertEquals(0, projects.progress(p.id()));
        assertThrows(EntityNotFoundException.class, () -> projects.addMilestone(99, "M", null, bd("1"), null, 1));
        assertThrows(ValidationException.class, () -> projects.addMilestone(p.id(), "", null, bd("1"), null, 1));
        assertThrows(ValidationException.class, () -> projects.addMilestone(p.id(), "M", null, bd("0"), null, 1));
        Milestone a = projects.addMilestone(p.id(), "Desain", "wireframe", bd("400"), null, 5);
        Milestone b = projects.addMilestone(p.id(), "Kode", null, bd("600"), null, -3);
        assertEquals(0, b.estimatedHours());
        assertEquals(2, projects.milestones(p.id()).size());
        assertTrue(projects.toggleMilestone(a.id()).done());
        assertEquals(50, projects.progress(p.id()));
        assertFalse(projects.toggleMilestone(a.id()).done());
        assertThrows(EntityNotFoundException.class, () -> projects.toggleMilestone(99));
        projects.deleteMilestone(b.id());
        assertEquals(1, projects.milestones(p.id()).size());
        assertThrows(EntityNotFoundException.class, () -> projects.deleteMilestone(b.id()));
    }

    @Test void applyDraftsCreatesMilestones() {
        Project p = projects.create(1, "Web", null, bd("1000"), TODAY.plusDays(10));
        List<Milestone> saved = projects.applyDrafts(p.id(), List.of(
                new MilestoneDraft("A", "s", 4, bd("100"), "r"), new MilestoneDraft("B", "s", 6, bd("200"), "r")));
        assertEquals(2, saved.size());
        assertEquals(TODAY.plusDays(10), saved.get(0).deadline());
        assertThrows(EntityNotFoundException.class, () -> projects.applyDrafts(99, List.of()));
    }
}
