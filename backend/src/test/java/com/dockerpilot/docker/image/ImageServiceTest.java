package com.dockerpilot.docker.image;

import com.dockerpilot.docker.DockerClientFactory;
import com.dockerpilot.docker.container.ContainerService;
import com.github.dockerjava.api.DockerClient;
import com.github.dockerjava.api.command.ListContainersCmd;
import com.github.dockerjava.api.command.ListImagesCmd;
import com.github.dockerjava.api.model.Container;
import com.github.dockerjava.api.model.Image;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class ImageServiceTest {

    @Test
    void usesAllContainerImageIdsInsteadOfTheDaemonImageCount() {
        DockerClientFactory factory = mock(DockerClientFactory.class);
        DockerClient client = mock(DockerClient.class);
        ListImagesCmd imagesCmd = mock(ListImagesCmd.class);
        ListContainersCmd containersCmd = mock(ListContainersCmd.class);
        when(factory.getClient()).thenReturn(client);
        when(client.listImagesCmd()).thenReturn(imagesCmd);
        when(client.listContainersCmd()).thenReturn(containersCmd);
        when(containersCmd.withShowAll(true)).thenReturn(containersCmd);

        Image used = image("sha256:111", -1);
        Image unused = image("sha256:222", -1);
        when(imagesCmd.exec()).thenReturn(List.of(used, unused));
        Container running = container("sha256:111", "running");
        Container stopped = container("sha256:111", "exited");
        Container unrelated = container("sha256:333", "running");
        when(containersCmd.exec()).thenReturn(List.of(running, stopped, unrelated));

        ContainerService containers = new ContainerService(factory, null, null, null);
        ImageService images = new ImageService(factory, null, containers, null, ".");

        assertThat(images.list(null, 1, 10).getItems())
                .extracting(ImageListItem::getContainers)
                .containsExactly(2, 0);
        verify(containersCmd).withShowAll(true);
        verify(containersCmd).exec();
    }

    private Image image(String id, int daemonCount) {
        Image image = mock(Image.class);
        when(image.getId()).thenReturn(id);
        when(image.getContainers()).thenReturn(daemonCount);
        return image;
    }

    private Container container(String imageId, String state) {
        Container container = mock(Container.class);
        when(container.getImageId()).thenReturn(imageId);
        when(container.getState()).thenReturn(state);
        return container;
    }
}
