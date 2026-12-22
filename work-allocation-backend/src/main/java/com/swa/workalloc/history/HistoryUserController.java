package com.swa.workalloc.history;

import com.swa.workalloc.security.CurrentUser;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/user/history")
@Tag(name = "User: History")
public class HistoryUserController {

    private final HistoryService historyService;

    public HistoryUserController(HistoryService historyService) {
        this.historyService = historyService;
    }

    @GetMapping
    @Operation(summary = "Own finished tasks with dates")
    public List<AllocationResponse> history() {
        CurrentUser user = CurrentUser.get();
        return historyService.ownHistory(user.organizationId(), user.userId());
    }
}
