package com.example.fuelrationingsystem;

import android.content.Context;
import android.database.Cursor;
import android.print.PrintAttributes;
import android.print.PrintDocumentAdapter;
import android.print.PrintManager;
import android.webkit.WebView;
import android.webkit.WebViewClient;

public class PrintHelper {
    Context context;

    public PrintHelper(Context context) {
        this.context = context;
    }

    public void printReport(Cursor cursor) {
        WebView webView = new WebView(context);
        webView.setWebViewClient(new WebViewClient() {
            @Override
            public void onPageFinished(WebView view, String url) {
                createWebPrintJob(view);
            }
        });

        StringBuilder html = new StringBuilder();
        html.append("<html><head><style>");
        html.append("body { font-family: sans-serif; padding: 2px; }");
        html.append(".date-header { width: 100%; background: #333; color: #fff; padding: 5px; margin: 10px 0 5px 0; font-weight: bold; text-align: center; clear: both; font-size: 14px; }");

        // ৩ কলামের লজিক
        html.append(".column-container { column-count: 3; column-gap: 10px; column-fill: auto; }");
        html.append("table { width: 100%; border-collapse: collapse; margin-bottom: 5px; break-inside: avoid; }");
        html.append("th, td { border: 1px solid #000; padding: 3px; text-align: center; font-size: 10px; }");
        html.append("th { background: #eee; }");
        html.append("</style></head><body>");

        html.append("<h2 style='text-align:center;'>ফুয়েল ডিস্ট্রিবিউশন রিপোর্ট</h2>");

        String lastDate = "";
        int serial = 1;

        if (cursor != null && cursor.moveToFirst()) {
            do {
                String plate = cursor.getString(1);
                String currentDate = cursor.getString(2);

                if (!currentDate.equals(lastDate)) {
                    if (!lastDate.equals("")) html.append("</table></div>");
                    html.append("<div class='date-header'>তারিখ: ").append(currentDate).append("</div>");
                    html.append("<div class='column-container'><table>");
                    // প্রতি কলামে হেডার
                    html.append("<tr><th style='width:30%'>SL</th><th style='width:70%'>নম্বর</th></tr>");
                    lastDate = currentDate;
                    serial = 1;
                }

                html.append("<tr><td>").append(serial++).append("</td><td>").append(plate).append("</td></tr>");

            } while (cursor.moveToNext());
            html.append("</table></div>");
        }
        html.append("</body></html>");
        webView.loadDataWithBaseURL(null, html.toString(), "text/HTML", "UTF-8", null);
    }

    private void createWebPrintJob(WebView webView) {
        PrintManager printManager = (PrintManager) context.getSystemService(Context.PRINT_SERVICE);
        if (printManager != null) {
            PrintDocumentAdapter printAdapter = webView.createPrintDocumentAdapter("Fuel_Report");
            printManager.print("Fuel Report", printAdapter, new PrintAttributes.Builder().build());
        }
    }
}