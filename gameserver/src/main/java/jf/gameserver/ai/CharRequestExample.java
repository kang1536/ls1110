package jf.gameserver.ai;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;

public class CharRequestExample {
    public static String sendGetRequest(String url) throws Exception {
        URL obj = new URL(url);
        HttpURLConnection con = (HttpURLConnection) obj.openConnection();
        con.setRequestMethod("GET");
        con.setRequestProperty("charset", "utf-8");

        try 
		{
            int responseCode = con.getResponseCode();
            if (responseCode == 200) 
			{
                try (BufferedReader in = new BufferedReader(new InputStreamReader(con.getInputStream()))) 
				{
                    StringBuilder response = new StringBuilder();
                    String inputLine;
                    while ((inputLine = in.readLine()) != null) 
					{
                        response.append(inputLine);
                    }
                    JsonObject jsonObject = JsonParser.parseString(response.toString()).getAsJsonObject();
                    return jsonObject.get("content").getAsString();
                }
            }
            throw new RuntimeException("GET request failed with response code: " + responseCode);
        } 
		finally {
            con.disconnect();
        }
    }

    public static String OnCharRequest(String msg) {
        try {
            String url = "http://api.qingyunke.com/api.php?key=free&appid=0&msg=" + msg;
            return sendGetRequest(url);
        } catch (Exception e) {
            return "网络或其他原因,请求失败!";
        }
    }
}
