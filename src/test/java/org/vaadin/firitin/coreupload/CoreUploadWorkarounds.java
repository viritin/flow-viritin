package org.vaadin.firitin.coreupload;

import com.vaadin.flow.component.AttachEvent;
import com.vaadin.flow.component.ComponentEventListener;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.upload.AllFinishedEvent;
import com.vaadin.flow.component.upload.Upload;
import com.vaadin.flow.component.upload.receivers.MultiFileMemoryBuffer;
import com.vaadin.flow.router.Route;
import com.vaadin.flow.server.streams.UploadHandler;
import org.vaadin.firitin.UploadFileHandler2Example;

import java.io.IOException;
import java.io.InputStream;
import java.time.LocalTime;
import java.util.Set;
import java.util.logging.Level;
import java.util.logging.Logger;

@Route
public class CoreUploadWorkarounds extends VerticalLayout {

    public CoreUploadWorkarounds() {

        Upload upload = new Upload();
        upload.setMaxFiles(1111);
        MultiFileMemoryBuffer multiFileMemoryBuffer = new MultiFileMemoryBuffer();
        upload.setReceiver(multiFileMemoryBuffer);
        upload.addSucceededListener(event -> {
            Set<String> files = multiFileMemoryBuffer.getFiles();
            System.out.println("Files in buffer: " + files);
        });

        add(upload);


        add("New upload component with custom upload handler");

        Upload myUpload = new Upload();
        myUpload.setUploadHandler((UploadHandler) uploadEvent -> {
            System.out.println("Upload started: " + uploadEvent.getFileName() + ' ' + uploadEvent.getContentType());
        });

        add(myUpload);
    }

    static class MyUpload extends Upload {

        @Override
        protected void onAttach(AttachEvent attachEvent) {
            super.onAttach(attachEvent);
            getElement().executeJs(
                    """
                                // avoid the default auto upload behaviour
                                // that immediately opens xhr for each file
                                this.noAuto = true;
                                const CLEAR = true;
                                const MAX_CONNECTIONS = 1; // Not confident any other number ever makes sense
                                this.queueNext = () => {
                                    const numConnections = this.files.filter(file => file.uploading).length;
                                    if(numConnections < MAX_CONNECTIONS) {
                                    // reverse to pick next in selection order
                                        const nextFileToUpload = this.files.slice().reverse().find(file => file.held)
                                        if (nextFileToUpload) {
                                            this.uploadFiles(nextFileToUpload)
                                        }
                                    }
                                }

                                // start uploading next file in queue when a file is successfully uploaded
                                this.addEventListener('upload-success', e => {
                                    if(CLEAR) {
                                        const index = this.files.indexOf(e.detail.file);
                                        if (index > -1) {
                                            this._removeFile(e.detail.file);
                                        }
                                    }
                                    this.queueNext();
                                });

                                // start uploading next file in queue also when there is an error when uploading the file
                                this.addEventListener('upload-error', () => {
                                    this.queueNext();
                                });

                                this.addEventListener('files-changed', (event) => {
                                    this.queueNext();
                                });

                                // This sends the request without obsolete and somewhat problematic multipart request
                                this.addEventListener("upload-request", e => {
                                    e.preventDefault(true); // I'll send this instead!!
                                    const xhr = event.detail.xhr;
                                    const file = event.detail.file;
                                    const name = encodeURIComponent(file.name);
                                    xhr.setRequestHeader('Content-Type', file.type);
                                    xhr.setRequestHeader('Content-Disposition', 'name=upload;attachment;filename="'+ name + '"');
                                    xhr.send(file);
                                });
                            """);

        }
    }
}
