package net.datasa.b1102.talktomo.controller;

import lombok.RequiredArgsConstructor;
import net.datasa.b1102.talktomo.PathConstants;
import net.datasa.b1102.talktomo.domain.dto.MailDTO;
import net.datasa.b1102.talktomo.service.MailService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;

@Controller
@RequestMapping(PathConstants.MAIL_BASE) // "/mail"
@RequiredArgsConstructor
public class MailController {

    private final MailService mailService;

    @GetMapping
    public String mailList(
            @RequestParam(name = "tab", defaultValue = "inbox") String tab,
            @AuthenticationPrincipal UserDetails userDetails,
            Model model,
            @PageableDefault(size = 10, sort = "timeSend", direction = Sort.Direction.DESC) Pageable pageable) {

        String currentUserId = userDetails.getUsername();
        Page<MailDTO> mailPage;
        String pageTitle;

        switch (tab) {
            case "sent":
                mailPage = mailService.getSentBox(currentUserId, pageable);
                pageTitle = "보낸 쪽지함";
                break;
            case "admin":
                mailPage = mailService.getAdminMessages(currentUserId, pageable);
                pageTitle = "관리자 메시지";
                break;
            case "feedback":
                mailPage = mailService.getFeedbackMessages(currentUserId, pageable);
                pageTitle = "수업 피드백";
                break;
            default: // "inbox"
                mailPage = mailService.getInbox(currentUserId, pageable);
                pageTitle = "받은 쪽지함";
                break;
        }

        model.addAttribute("activeView", "list");
        model.addAttribute("activeTab", tab);
        model.addAttribute("pageTitle", pageTitle);
        model.addAttribute("mailPage", mailPage);

        return "messaging";
    }

    @GetMapping("/view/{mailId}")
    public String mailView(
            @PathVariable("mailId") Integer mailId,
            @RequestParam(name = "tab", defaultValue = "inbox") String tab,
            @AuthenticationPrincipal UserDetails userDetails,
            Model model) {

        String currentUserId = userDetails.getUsername();
        MailDTO mailDTO = mailService.readMessage(mailId, currentUserId)
                .orElseThrow(() -> new IllegalArgumentException("존재하지 않는 쪽지 ID입니다: " + mailId));

        model.addAttribute("activeView", "read");
        model.addAttribute("activeTab", tab);
        model.addAttribute("currentMail", mailDTO);
        model.addAttribute("currentUserId", currentUserId);

        return "messaging";
    }

    /**
     * ✅ [추가] 새 쪽지 작성 페이지를 보여주는 메소드
     */
    @GetMapping("/compose")
    public String mailCompose(
            @RequestParam(name = "to", required = false) String recipient,
            Model model) {

        MailDTO newMail = new MailDTO();
        if (recipient != null) {
            newMail.setReceiver(recipient);
        }

        model.addAttribute("activeView", "compose");
        model.addAttribute("activeTab", "compose");
        model.addAttribute("newMail", newMail);

        return "messaging";
    }

    @PostMapping("/send")
    public String sendMail(
            @ModelAttribute MailDTO mailDTO,
            @AuthenticationPrincipal UserDetails userDetails,
            RedirectAttributes redirectAttributes) {
        String senderId = userDetails.getUsername();
        mailService.sendMail(mailDTO, senderId);
        redirectAttributes.addFlashAttribute("successMessage", "쪽지를 성공적으로 보냈습니다.");
        return "redirect:/mail?tab=sent";
    }

    // ✅ [신규] 쪽지 한 개 삭제
    @PostMapping("/delete/{mailId}")
    public String deleteMail(@PathVariable("mailId") Integer mailId,
                             @RequestParam(name = "from", defaultValue = "inbox") String fromTab,
                             @AuthenticationPrincipal UserDetails userDetails,
                             RedirectAttributes redirectAttributes) {
        try {
            mailService.deleteMail(mailId, userDetails.getUsername());
            redirectAttributes.addFlashAttribute("successMessage", "쪽지가 삭제되었습니다.");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", e.getMessage());
        }
        return "redirect:/mail?tab=" + fromTab;
    }

    // ✅ [신규] 선택한 쪽지들을 일괄 삭제
    @PostMapping("/delete/batch")
    public String deleteMailBatch(@RequestParam(name = "mailIds", required = false) List<Integer> mailIds,
                                  @RequestParam("currentTab") String currentTab,
                                  @AuthenticationPrincipal UserDetails userDetails,
                                  RedirectAttributes redirectAttributes) {
        if (mailIds == null || mailIds.isEmpty()) {
            redirectAttributes.addFlashAttribute("errorMessage", "선택된 쪽지가 없습니다.");
            return "redirect:/mail?tab=" + currentTab;
        }
        try {
            mailService.deleteMailBatch(mailIds, userDetails.getUsername());
            redirectAttributes.addFlashAttribute("successMessage", mailIds.size() + "개의 쪽지를 삭제했습니다.");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", "쪽지 삭제 중 오류가 발생했습니다.");
        }
        return "redirect:/mail?tab=" + currentTab;
    }
}