package com.example.fuelrationingsystem;

import android.annotation.SuppressLint;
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
        html.append("body { font-family: 'SutonnyMJ', sans-serif; padding: 10px; }");

        // তারিখের হেডারের স্টাইল
        html.append(".date-header { width: 100%; background: #444; color: #fff; padding: 6px; margin: 15px 0 8px 0; font-weight: bold; text-align: center; font-size: 14px; border-radius: 4px; }");

        // ৩ কলামের কন্টেইনার লজিক
        html.append(".column-container { column-count: 3; column-gap: 15px; column-rule: 1px solid #ddd; }");

        // প্রতিটি রো (Row) এর ডিজাইন (টেবিলের বদলে ফ্লেক্স ব্যবহার করা হয়েছে যাতে কলাম ব্রেক সুন্দর হয়)
        html.append(".item-row { display: flex; border: 0.5px solid #000; margin-bottom: -0.5px; break-inside: avoid; page-break-inside: avoid; }");
        html.append(".sl { width: 25%; background: #f2f2f2; border-right: 0.5px solid #000; padding: 3px; text-align: center; font-size: 11px; font-weight: bold; }");
        html.append(".plate { width: 75%; padding: 3px; text-align: center; font-size: 12px; }");

        html.append("h2 { text-align: center; color: #333; margin-bottom: 20px; text-decoration: underline; }");
        html.append("</style></head><body>");

        html.append("<h2>ফুয়েল ডিস্ট্রিবিউশন রিপোর্ট</h2>");

        String lastDate = "";
        int serial = 1;

        if (cursor != null && cursor.moveToFirst()) {
            do {
                @SuppressLint("Range") String plate = cursor.getString(1); // ডাটাবেস অনুযায়ী ইনডেক্স চেক করে নিও
                @SuppressLint("Range") String currentDate = cursor.getString(2);

                // তারিখ পরিবর্তন হলে নতুন সেকশন শুরু
                if (!currentDate.equals(lastDate)) {
                    if (!lastDate.equals("")) {
                        html.append("</div>"); // আগের কলাম কন্টেইনার বন্ধ
                    }
                    html.append("<div class='date-header'>তারিখ: ").append(currentDate).append("</div>");
                    html.append("<div class='column-container'>"); // নতুন তারিখের জন্য ৩-কলাম শুরু
                    lastDate = currentDate;
                    serial = 1;
                }

                // ডাটা রো যোগ করা
                html.append("<div class='item-row'>");
                html.append("<div class='sl'>").append(serial++).append("</div>");
                html.append("<div class='plate'>").append(plate).append("</div>");
                html.append("</div>");

            } while (cursor.moveToNext());

            html.append("</div>"); // শেষ কলাম কন্টেইনার বন্ধ
        }

        html.append("</body></html>");

        // UTF-8 এনকোডিং নিশ্চিত করা যাতে বাংলা ফন্ট ঠিক থাকে
        webView.loadDataWithBaseURL(null, html.toString(), "text/HTML", "UTF-8", null);
    }

    private void createWebPrintJob(WebView webView) {
        PrintManager printManager = (PrintManager) context.getSystemService(Context.PRINT_SERVICE);
        if (printManager != null) {
            PrintDocumentAdapter printAdapter = webView.createPrintDocumentAdapter("Fuel_Report_" + System.currentTimeMillis());
            PrintAttributes attributes = new PrintAttributes.Builder()
                    .setMediaSize(PrintAttributes.MediaSize.ISO_A4)
                    .setResolution(new PrintAttributes.Resolution("pdf", "pdf", 600, 600))
                    .setMinMargins(PrintAttributes.Margins.NO_MARGINS)
                    .build();
            printManager.print("Fuel Report", printAdapter, attributes);
        }
    }
}