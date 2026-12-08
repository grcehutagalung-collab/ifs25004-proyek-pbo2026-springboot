package org.delcom.ifs25004springbootfreelanceflow.adapter.ai;

import java.io.IOException;

@FunctionalInterface
public interface HttpSender {
    String post(String url, String apiKey, String jsonBody) throws IOException, InterruptedException;
}
