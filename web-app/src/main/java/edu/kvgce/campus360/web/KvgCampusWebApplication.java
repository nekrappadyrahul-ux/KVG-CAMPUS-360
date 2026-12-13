package edu.kvgce.campus360.web;

import com.vaadin.flow.component.page.AppShellConfigurator;
import com.vaadin.flow.server.PWA;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
public class KvgCampusWebApplication implements AppShellConfigurator {
    public static void main(String[] args) {
        SpringApplication.run(KvgCampusWebApplication.class, args);
    }
}
