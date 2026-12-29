package org.vaadin.firitin.issues;

import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.tabs.Tab;
import com.vaadin.flow.component.tabs.TabSheet;
import com.vaadin.flow.router.Route;
import org.vaadin.firitin.components.DynamicFileDownloader;

import java.io.IOException;
import java.io.OutputStream;

@Route
public class DownloaderExamples extends VerticalLayout {
    public DownloaderExamples() {
        add(createRegularExample(), createRegularExample2());
    }

    private Div createRegularExample() {

        var button = new Button("RB 1");

        var downloader = new DynamicFileDownloader();
        downloader.withFileNameGenerator(request -> "Simple-doc.docx").setFileHandler(this::fileHandler);
        downloader.addDownloadStartedListener(event -> {
            Notification.show("RB1: Download started");
        });
        downloader.addDownloadFinishedListener(event -> Notification.show("RB1: Download finished"));
        downloader.addDownloadFailedListener(event -> Notification.show("RB1: Download failed"));

        downloader.add(button);

        return new Div(downloader);
    }

    private Div createRegularExample2() {

        var button = new Button("RB 2");

        var downloader = new DynamicFileDownloader();
        downloader.withFileNameGenerator(request -> "Simple-doc.docx").setFileHandler(this::fileHandler);
        downloader.addDownloadStartedListener(event -> {
            Notification.show("RB2: Download started");
        });
        downloader.addDownloadFinishedListener(event -> Notification.show("RB2: Download finished"));
        downloader.addDownloadFailedListener(event -> Notification.show("RB2: Download failed"));

        downloader.add(button);

        return new Div(downloader);
    }

    private Div createTabExample() {
        var tabs = new TabSheet();

        var button1 = new Button("In tabsheet (should work)");
        var button2 = new Button("In tabsheet (broken)");
        var downloader1 = new DynamicFileDownloader();
        downloader1.withFileNameGenerator(request -> "Simple-doc.docx").setFileHandler(this::fileHandler);
        downloader1.addDownloadStartedListener(event -> Notification.show("TS1: Download started"));
        downloader1.addDownloadFinishedListener(event -> Notification.show("TS1: Download finished"));
        downloader1.addDownloadFailedListener(event -> Notification.show("TS1: Download failed"));
        downloader1.add(button1);

        var downloader2 = new DynamicFileDownloader();
        downloader2.withFileNameGenerator(request -> "Simple-doc.docx").setFileHandler(this::fileHandler);
        downloader2.addDownloadStartedListener(event -> Notification.show("TS2: Download started"));
        downloader2.addDownloadFinishedListener(event -> Notification.show("TS2: Download finished"));
        downloader2.addDownloadFailedListener(event -> Notification.show("TS2: Download failed"));
        downloader2.add(button2);

        tabs.add(new Tab("First / initally open tab"), downloader1);
        tabs.add(new Tab("Second / initially hidden tab"), downloader2);
        tabs.setWidthFull();
        tabs.setHeight("400px");

        return new Div(tabs);
    }

    private void fileHandler(OutputStream outputStream) {
        try {
            outputStream.write("Hello world".getBytes());
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }
}