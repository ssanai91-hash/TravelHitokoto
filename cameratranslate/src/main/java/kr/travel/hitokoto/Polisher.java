package kr.travel.hitokoto;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import org.json.JSONArray;
import org.json.JSONObject;

/**
 * Smooths camera translations with the Claude API, using the learner's own API key stored only on the phone.
 * All recognised lines go in one request so the model sees the whole sign or menu; it returns natural Korean
 * for each line plus a one-line note on what the picture is. Only the recognised Japanese text is sent, never
 * the picture. Blocking: call off the main thread.
 */
final class Polisher {
    static final String KEY_PREF="anthropic_key",WORKSPACE_PREF="anthropic_workspace";
    static final String MODEL="claude-haiku-5-5";
    private static final String ENDPOINT="https://api.anthropic.com/v1/messages";
    private static final int MAX_LINES=40,MAX_CHARS=300;

    static final class Result {
        final List<String> lines;final String note;
        Result(List<String> lines,String note){this.lines=lines;this.note=note;}
    }

    private static final String SYSTEM="너는 일본어 간판·메뉴판·안내문을 한국 여행자에게 옮겨 주는 번역가다. "
        +"직역하지 말고 한국 사람이 실제로 쓰는 자연스럽고 매끄러운 한국어로 옮긴다. "
        +"음식·상품 이름은 '일본어 발음(무엇인지 짧은 설명)'처럼 알아보기 쉽게 쓴다. 가격·시간·숫자는 그대로 둔다. "
        +"글자 인식 오류로 보이는 글자는 문맥으로 바로잡되, 없는 내용을 지어내지 않는다.";

    /** Returns natural Korean per line (same order and count) and a short note; throws with a readable message on failure. */
    static Result polish(String apiKey,String workspace,List<String> japanese) throws Exception {
        List<String> input=new ArrayList<>();
        for(String s:japanese){if(input.size()==MAX_LINES)break;input.add(s.length()>MAX_CHARS?s.substring(0,MAX_CHARS):s);}
        String user="다음은 카메라로 찍은 화면에서 인식한 일본어 글자 덩어리 목록(JSON 배열)이다.\n"
            +"같은 순서, 같은 개수로 번역해서 JSON 객체 하나만 출력해. 다른 말은 쓰지 마.\n"
            +"형식: {\"lines\":[\"번역1\",\"번역2\",...],\"note\":\"이 화면이 무엇인지와 알아 두면 좋은 점을 한두 문장\"}\n\n"
            +new JSONArray(input).toString();
        JSONObject body=new JSONObject();
        body.put("model",MODEL);body.put("max_tokens",2000);body.put("system",SYSTEM);
        body.put("messages",new JSONArray().put(new JSONObject().put("role","user").put("content",user)));

        HttpURLConnection c=(HttpURLConnection)new URL(ENDPOINT).openConnection();
        try{
            c.setConnectTimeout(10000);c.setReadTimeout(30000);c.setDoOutput(true);c.setRequestMethod("POST");
            c.setRequestProperty("x-api-key",apiKey);
            // Keys not scoped to one workspace (sk-ant-usr…) must name the workspace on every request.
            if(workspace!=null&&!workspace.isEmpty())c.setRequestProperty("anthropic-workspace-id",workspace);
            c.setRequestProperty("anthropic-version","2023-06-01");
            c.setRequestProperty("content-type","application/json");
            try(OutputStream out=c.getOutputStream()){out.write(body.toString().getBytes(StandardCharsets.UTF_8));}
            int code=c.getResponseCode();
            String text=read(code>=400?c.getErrorStream():c.getInputStream());
            if(code>=400)throw new Exception(explain(code,text));
            JSONArray content=new JSONObject(text).getJSONArray("content");
            StringBuilder answer=new StringBuilder();
            for(int i=0;i<content.length();i++){JSONObject part=content.getJSONObject(i);if("text".equals(part.optString("type")))answer.append(part.optString("text"));}
            String raw=answer.toString();
            int a=raw.indexOf('{'),b=raw.lastIndexOf('}');
            if(a<0||b<a)throw new Exception("다듬은 번역을 읽지 못했어요");
            JSONObject json=new JSONObject(raw.substring(a,b+1));
            JSONArray arr=json.getJSONArray("lines");
            List<String> lines=new ArrayList<>();
            for(int i=0;i<arr.length();i++)lines.add(arr.optString(i,""));
            if(lines.size()!=input.size())throw new Exception("다듬은 번역의 줄 수가 맞지 않아요");
            return new Result(lines,json.optString("note",""));
        }finally{c.disconnect();}
    }

    /** Smallest possible request to check the key, credit and model. Returns a message for the learner. */
    static String check(String apiKey,String workspace){
        try{
            JSONObject body=new JSONObject();
            body.put("model",MODEL);body.put("max_tokens",16);
            body.put("messages",new JSONArray().put(new JSONObject().put("role","user").put("content","「駅」를 한국어 한 단어로만 번역해.")));
            HttpURLConnection c=(HttpURLConnection)new URL(ENDPOINT).openConnection();
            try{
                c.setConnectTimeout(10000);c.setReadTimeout(20000);c.setDoOutput(true);c.setRequestMethod("POST");
                c.setRequestProperty("x-api-key",apiKey);
            // Keys not scoped to one workspace (sk-ant-usr…) must name the workspace on every request.
            if(workspace!=null&&!workspace.isEmpty())c.setRequestProperty("anthropic-workspace-id",workspace);c.setRequestProperty("anthropic-version","2023-06-01");c.setRequestProperty("content-type","application/json");
                try(OutputStream out=c.getOutputStream()){out.write(body.toString().getBytes(StandardCharsets.UTF_8));}
                int code=c.getResponseCode();
                String text=read(code>=400?c.getErrorStream():c.getInputStream());
                if(code>=400)return "실패 (HTTP "+code+")\n"+explain(code,text);
                JSONArray content=new JSONObject(text).getJSONArray("content");
                String answer=content.length()>0?content.getJSONObject(0).optString("text"):"";
                return "연결 성공 ("+MODEL+")\n駅 → "+answer.trim()+"\n\n이제 찍으면 Claude가 번역을 다듬어요.";
            }finally{c.disconnect();}
        }catch(java.net.UnknownHostException e){return "실패: 인터넷에 연결되지 않았어요";}
        catch(Exception e){return "실패: "+e.getClass().getSimpleName()+(e.getMessage()==null?"":" "+e.getMessage());}
    }

    /** Turns an API error into what to do about it, keeping the server's own reason. */
    static String explain(int code,String body){
        String type="",message="";
        try{JSONObject e=new JSONObject(body).getJSONObject("error");type=e.optString("type");message=e.optString("message");}catch(Exception ignored){}
        String lower=message.toLowerCase(java.util.Locale.ROOT);
        if(lower.contains("credit balance"))return "크레딧이 부족해요. 콘솔 Billing에서 충전해 주세요";
        if(lower.contains("anthropic-workspace-id"))return "이 키는 워크스페이스 ID가 필요해요. 콘솔 Settings → Workspaces에서 wrkspc_로 시작하는 ID를 복사해 '워크스페이스 ID' 칸에 넣거나, 워크스페이스 안에서 만든 키(sk-ant-api…)를 쓰세요";
        if(lower.contains("workspace"))return "워크스페이스 설정을 확인해 주세요: "+message;
        if(code==401)return "API 키가 맞지 않아요. API Keys에서 새 키를 만들어 처음부터 끝까지 복사해 넣어 주세요";
        if(code==403)return "이 키로는 쓸 수 없어요(권한 없음): "+message;
        if(code==404)return "모델을 찾지 못했어요("+MODEL+"): "+message;
        if(code==429)return "요청이 많아요. 잠시 뒤 다시 찍어 주세요";
        if(code==529||code>=500)return "Claude 서버가 바빠요. 잠시 뒤 다시 찍어 주세요";
        return "Claude 오류 "+code+(type.isEmpty()?"":" "+type)+(message.isEmpty()?"":": "+message);
    }

    private static String read(InputStream in) throws Exception {
        if(in==null)return "";
        try(InputStream s=in){ByteArrayOutputStream b=new ByteArrayOutputStream();byte[] buf=new byte[8192];int n;while((n=s.read(buf))>0)b.write(buf,0,n);return b.toString("UTF-8");}
    }
}
