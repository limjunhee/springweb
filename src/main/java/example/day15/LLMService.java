package example.day15;

import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import lombok.RequiredArgsConstructor;

/*
    LLM : 대규모 언어 모델 => AI 모델
    LLM API : 각 LLM 회사에서 API 제공 , API(유료/무료 구분)\
    * https://aistudio.google.com/ API 키 발급 -> application.properties

*/

@Service
@RequiredArgsConstructor 
public class LLMService {
    // google ai key
    @Value("${api.gemini-key}")
    public String geminiApiKey;

    // api 호출 라이브러리
    private final WebClient webClient = WebClient.builder().build();
    
    // 직렬화 라이브러리
    private ObjectMapper objectMapper = new ObjectMapper();

    // 1. LLM API 메소드 호출
    public String LLMCall( String prompt ){
        // 1) 프롬프트 구성
        // 참고 :
        // https://ai.google.dev/api/interactions-api?hl=ko&_gl=1*2gfwr8*_up*MQ..*_ga*MjAwMjU1MDk1MC4xNzkxNzY5OTQ2*_ga_P1DBVKWT6V*czE3OTE3Njk5NDYkbzEkZzAkdDE3OTE3NzAxNjAkajYwJGwwJGgxMDU3OTY0NjQ2
        //
        Map<String, Object> requestBody = Map.of("contents", List.of(
                Map.of("parts", List.of(
                        Map.of("text", prompt)))));

        // 2) WebClient 이용하여 LLM API 호출
        Map<String, Object> response = webClient.post()
                .uri("https://generativelanguage.googleapis.com/v1beta/models/gemini-3.5-flash-lite:generateContent?key={key}",
                        geminiApiKey)
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(requestBody)
                .retrieve()
                .bodyToMono(Map.class)
                .block(); // 비동기로 끝

        System.out.println(response);

        // 응답 자료에서 text 속성값만 추출함
        JsonNode root = objectMapper.valueToTree(response); // map -> json
        JsonNode textNode = root.at("/candidates/0/content/parts/0/text"); // AI 응답 본문 추출
        return textNode.asText();
    }
    // 2. 프롬프트 요청하여 응답 받기
    public String chat1( String prompt ){
        return LLMCall(prompt);
    }

    // 3. 데이터베이스내 자료 + 프롬프트 조합
    private final DeliveryLogRepository deliveryLogRepository;
    public String chat2( ){
        // 1. 로그 엔티티 모두 꺼내기
        List<DeliveryLog> logList = deliveryLogRepository.findAll();

        // 2. 엔티티를 JSON으로 직렬화
        try {
            String jsonContext = objectMapper.writeValueAsString(logList);
            // 3. 프롬프트 작성
            // String """ 문자열(프롬프트) """ + DB자료
            String prompt = """
                    배송 및 반품 로그데이터이며, 데이터들을 분석하여 아래와 같이 보고서 작성
                    1. 배송 일수가 길거나, 반품률이 높은 지점 식별
                    2. 파손, 배송 지연, 단순 변심 등 반품 패턴을 분석
                    3. 배송사 별로 배송 통계(개수, 평균, 반품비율) 작성
                    [데이터]
                    """ + jsonContext;

            return LLMCall(prompt);
        } catch (Exception e) {
            System.out.println(e);
        }

        return null;
    }

    // 3. 프롬프트 연결(질문->답->질문->답->질문... 반복)
    public String chat3(String topic){
        // 1. 프롬프트1 작성
        // String.format("문자열 형식문자 문자열", 값1)
        String prompt1 = String.format("""
                고객 배송 불만 접 내용 : %s
                위 내용에서 1.귀책 사유 / 2. 상품 피해 심각도(상/중/하) 판단해 3줄 요약해줘.
                """, topic);

        String result1 = LLMCall(prompt1);

        // 2. 프롬프트2 작성
        String prompt2 = String.format("""
                접수 내용 : %s
                1차 분석 결과 : %s
                위 분석을 토대로 배송 팀이 구체적인 조치 방안 제안해줘.
                """, topic, result1);

        String result2 = LLMCall(prompt2);

        // 3. 프롬프트3 작성
        String prompt3 = String.format("""
                1차 분석: %s
                2차 조치 방안: %s
                위 내용으로 고객에게 보낼 친절한 메시지 초안 작성해줘.
                """, result1, result2);
        
        String result3 = LLMCall(prompt3);

        return result3;
    }
}