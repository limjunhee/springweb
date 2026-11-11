package example.day15;

import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;


@RestController 
@RequiredArgsConstructor 
@RequestMapping("/api")
@CrossOrigin(origins = "http://localhost:5173")
public class LLMController {
    private final LLMService llmService;

    // 1.
    @GetMapping("/chat1")
    public String chat1(@RequestParam("prompt") String prompt) {
        return llmService.chat1(prompt);
    }
    
    @GetMapping("chat2")
    public String chat2() {
        return llmService.chat2();
    }

    @GetMapping("chat3")
    public String chat3(@RequestParam("topic") String topic) {
        return llmService.chat3(topic);
    }
    
    
}
