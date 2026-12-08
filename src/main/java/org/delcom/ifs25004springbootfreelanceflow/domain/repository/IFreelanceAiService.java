package org.delcom.ifs25004springbootfreelanceflow.domain.repository;

import org.delcom.ifs25004springbootfreelanceflow.domain.entity.MilestoneDraft;
import org.delcom.ifs25004springbootfreelanceflow.domain.entity.ReminderRequest;
import java.util.List;

public interface IFreelanceAiService {
    List<MilestoneDraft> breakBrief(String brief);
    String draftReminder(ReminderRequest request);
}
