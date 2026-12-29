package org.vaadin.firitin.issues;

import com.vaadin.flow.component.AttachEvent;
import com.vaadin.flow.component.DetachEvent;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.tabs.Tab;
import com.vaadin.flow.component.tabs.TabSheet;
import com.vaadin.flow.component.treegrid.TreeGrid;
import com.vaadin.flow.data.provider.hierarchy.TreeData;
import com.vaadin.flow.router.Route;
import org.vaadin.firitin.components.DynamicFileDownloader;

import java.io.IOException;
import java.io.OutputStream;

@Route
public class DisablingDownloaderOnClickInTreeGrid extends VerticalLayout {

    public DisablingDownloaderOnClickInTreeGrid() {
        TreeGrid<String> stringTreeGrid = new TreeGrid<>() {
            {

                addHierarchyColumn(item -> item).setHeader("String Item");
                addComponentColumn(item -> {
                    DynamicFileDownloader downloader = new DynamicFileDownloader(out -> {
                        try (OutputStream outputStream = out) {
                            // Simulate file download by writing some content
                            outputStream.write(("Content for " + item).getBytes());
                        } catch (IOException e) {
                            e.printStackTrace();
                        }

                    });
                    downloader.addDownloadFinishedListener(e -> {
                        // Optionally handle download finished event
                        System.out.println("Download finished for item: " + item);
                        downloader.setEnabled(true);
                    });
                    downloader.setText("⬇️");
                    downloader.setDisableOnClick(true);

                    return downloader;
                }).setHeader("Download");
            }
        };

        TreeData<String> stringTreeData = new TreeData<>();
        stringTreeData.addRootItems("Root 1", "Root 2", "Root 3");
        stringTreeGrid.setTreeData(stringTreeData);

        add(stringTreeGrid);

    }
}