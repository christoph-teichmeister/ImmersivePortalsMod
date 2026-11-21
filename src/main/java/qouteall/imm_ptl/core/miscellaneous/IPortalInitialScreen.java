package qouteall.imm_ptl.core.miscellaneous;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.ImageWidget;
import net.minecraft.client.gui.components.MultiLineTextWidget;
import net.minecraft.client.gui.components.StringWidget;
import net.minecraft.client.gui.layouts.HeaderAndFooterLayout;
import net.minecraft.client.gui.layouts.LinearLayout;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import qouteall.imm_ptl.core.platform_specific.IPConfig;

public class IPortalInitialScreen extends Screen {
    private static final int PAGE_NUM = 4;
    
    private final Runnable onClose;
    
    private final Button prevButton;
    private final StringWidget pageNumberWidget;
    private final Button iKnowButton;
    
    private final ImageWidget iconWidget;
    private final StringWidget titleWidget;
    
    private final MultiLineTextWidget contentWidget;
    
    private int currentPageIndex = 0;
    
    private HeaderAndFooterLayout layout;
    
    public IPortalInitialScreen(Runnable onClose) {
        super(Component.empty());
        this.onClose = onClose;
        
        // 26.x: Screen sets the final minecraft and font fields in its constructor
        
        prevButton = Button.builder(
            Component.translatable("iportal.initial_screen.prev"),
            button -> onPrevious()
        ).build();
        
        pageNumberWidget = new StringWidget(
            Component.empty(),
            font
        );
        
        iKnowButton = Button.builder(
            Component.translatable("iportal.initial_screen.i_know"),
            button -> onIKnow()
        ).build();
        
        iconWidget = ImageWidget.texture(
            30, 30,
            Identifier.fromNamespaceAndPath("immersive_portals", "icon.png"),
            30, 30
        );
        
        titleWidget = new StringWidget(
            Component.translatable("iportal.initial_screen.title"),
            font
        );
        
        contentWidget = new MultiLineTextWidget(
            Component.empty(),
            font
        );
    }
    
    private void onPrevious() {
        if (currentPageIndex > 0) {
            currentPageIndex--;
            updateUiStatus(currentPageIndex);
        }
    }
    
    private void onIKnow() {
        if (currentPageIndex == PAGE_NUM - 1) {
            IPConfig config = IPConfig.getConfig();
            config.initialScreenShown = true;
            config.saveConfigFile();
            
            onClose();
        }
        else {
            currentPageIndex++;
            updateUiStatus(currentPageIndex);
        }
    }
    
    private void updateUiStatus(int newPageIndex) {
        this.currentPageIndex = newPageIndex;
        
        prevButton.visible = newPageIndex > 0;
        
        Component pageNumber = Component.literal("%d / %d".formatted(newPageIndex + 1, PAGE_NUM));
        pageNumberWidget.setMessage(pageNumber);
        // 26.x StringWidget has no text alignment: size it to the text, the layout centers it
        pageNumberWidget.setWidth(font.width(pageNumber));
        
        contentWidget.setMessage(
            Component.translatable(
                "iportal.initial_screen.content." + newPageIndex
            )
        );
        
        if (layout != null) {
            layout.arrangeElements();
        }
    }
    
    @Override
    public void onClose() {
        onClose.run();
    }
    
    @Override
    public void init() {
        contentWidget.setMaxWidth(this.width - 40);
        pageNumberWidget.setHeight(iKnowButton.getHeight());
        // footer row: 6 paddings of 5, the page number (~50) and two buttons, kept 8 px inside each edge
        int buttonWidth = Math.min(Button.DEFAULT_WIDTH, (this.width - 2 * 8 - 6 * 5 - 50) / 2);
        prevButton.setWidth(buttonWidth);
        iKnowButton.setWidth(buttonWidth);
        titleWidget.setHeight(iconWidget.getHeight());
        
        addRenderableWidget(prevButton);
        addRenderableWidget(pageNumberWidget);
        addRenderableWidget(iKnowButton);
        addRenderableWidget(iconWidget);
        addRenderableWidget(titleWidget);
        addRenderableWidget(contentWidget);
        
        layout = new HeaderAndFooterLayout(
            this, 60, 33
        );
        
        LinearLayout headerLayout = layout.addToHeader(LinearLayout.horizontal());
        headerLayout.addChild(iconWidget, headerLayout.defaultCellSetting().padding(5));
        // own cell settings (defaultCellSetting() is shared and reset below); right padding mirrors
        // the icon cell (5 + 30 + 5) so the title text sits at the screen center
        headerLayout.addChild(titleWidget, headerLayout.newCellSettings().padding(5, 5, 5 + iconWidget.getWidth() + 5 + 5, 5));
        
        LinearLayout contentLayout = layout.addToContents(LinearLayout.vertical());
        contentLayout.addChild(contentWidget, headerLayout.defaultCellSetting().padding(5));
        
        LinearLayout footerLayout = layout.addToFooter(LinearLayout.horizontal());
        footerLayout.addChild(prevButton, footerLayout.defaultCellSetting().padding(5));
        footerLayout.addChild(pageNumberWidget, footerLayout.defaultCellSetting().padding(5));
        footerLayout.addChild(iKnowButton, footerLayout.defaultCellSetting().padding(5));
        
        updateUiStatus(currentPageIndex); // also arranges the layout
    }
}
