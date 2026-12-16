package org.vaadin.firitin.appframework;

import com.vaadin.flow.component.AttachEvent;
import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.HasComponents;
import com.vaadin.flow.component.HasText;
import com.vaadin.flow.component.applayout.AppLayout;
import com.vaadin.flow.component.applayout.DrawerToggle;
import com.vaadin.flow.component.dependency.StyleSheet;
import com.vaadin.flow.component.html.Footer;
import com.vaadin.flow.component.html.H1;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.Header;
import com.vaadin.flow.component.orderedlayout.FlexComponent;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.Scroller;
import com.vaadin.flow.dom.Style;
import com.vaadin.flow.router.AfterNavigationEvent;
import com.vaadin.flow.router.AfterNavigationObserver;
import org.vaadin.firitin.components.orderedlayout.VScroller;
import org.vaadin.firitin.util.style.VaadinCssProps;

import java.util.Map;
import java.util.Stack;
import java.util.WeakHashMap;

/**
 * Opinionated helpers and defaults for Vaadin {@link AppLayout}. Provides subviews and
 * a slot for view specific components in navbar (will be automatically cleaned up on navigation).
 */
@StyleSheet("context://assets/org/vaadin/firitin/components/app-layout.css")
public abstract class VAppLayout extends AppLayout implements AfterNavigationObserver {

    // Latency compensation for navigation from the menu. A SideNav item
    // navigates on the server, so nothing moved until the response came back:
    // on a slow link a click or a tap seemed to do nothing for a moment. On the
    // click, the item is marked "nav-pending" at once, and the layout too, which
    // the stylesheet uses to show the item as the current one and to start
    // dimming the old view. Both marks go as soon as the new view is in (the
    // content changes and the item becomes current), when the round trip ends
    // without that (Vaadin's connection state returns to "connected": a refused
    // or rerouted navigation), or after a timeout should neither happen.
    // Client-only attributes on purpose: the [current] state the SideNav owns is
    // left alone, so a navigation that goes elsewhere cannot leave a stale
    // highlight behind.
    //
    // Subclasses can mark their own navigation items through
    // this.__viritinNav.mark(item, attribute), where attribute is the one the
    // item gets once it is current (MobileMainLayout's bottom bar does). A layout
    // that keeps a wrapper in the content area and swaps views inside it marks
    // the wrapper with the "viritin-content-frame" class, so the arrival of the
    // new view is noticed inside it.
    private static final String NAV_PENDING_JS = """
        const layout = this;
        if (layout.__viritinNav) return;
        let timer;
        let pending, currentAttribute;
        const clear = () => {
          clearTimeout(timer);
          pending = null;
          itemArrived.disconnect();
          contentArrived.disconnect();
          layout.removeAttribute('nav-pending');
          layout.querySelectorAll('[nav-pending]')
              .forEach(item => item.removeAttribute('nav-pending'));
        };
        // Marks the item and the layout until the item gets the attribute that
        // says it is current. A SideNav item sets [current] itself a moment
        // after the view has arrived, once the location has changed, and
        // clearing at the view's arrival flashed the old item as current for a
        // frame. So when the view is in (or the round trip is over) without the
        // item being current, the marks stay a little longer, for a navigation
        // that went elsewhere or nowhere.
        const mark = (item, attribute) => {
          if (!layout.hasAttribute('nav-feedback')) return;
          clear();
          pending = item;
          currentAttribute = attribute;
          item.setAttribute('nav-pending', '');
          layout.setAttribute('nav-pending', '');
          timer = setTimeout(clear, 10000);
          // the view replaces the content element, or arrives in a frame kept there
          contentArrived.observe(layout, { childList: true });
          const content = Array.from(layout.children).find(c => !c.hasAttribute('slot'));
          if (content && content.classList.contains('viritin-content-frame')) {
            contentArrived.observe(content, { childList: true });
          }
          itemArrived.observe(item, { attributes: true, attributeFilter: [attribute] });
        };
        const settle = () => {
          if (!pending) return;
          if (pending.hasAttribute(currentAttribute)) {
            clear();
          } else {
            clearTimeout(timer);
            timer = setTimeout(clear, 300);
          }
        };
        const itemArrived = new MutationObserver(settle);
        const contentArrived = new MutationObserver(settle);
        layout.__viritinNav = { mark, settle };
        layout.addEventListener('click', e => {
          if (e.button !== 0 || e.metaKey || e.ctrlKey || e.shiftKey || e.altKey) return;
          // A SideNav item's own link, not its expand toggle
          const path = e.composedPath();
          const sideItem = path.find(node => node.localName === 'vaadin-side-nav-item');
          if (!sideItem) return;
          const own = path.find(node => node.localName === 'a' && node.getRootNode().host === sideItem);
          if (own && sideItem.path != null && !sideItem.disabled && !sideItem.current
              && !sideItem.target && !sideItem.routerIgnore) {
            mark(sideItem, 'current');
          }
        }, true);
        const state = window.Vaadin && window.Vaadin.connectionState;
        if (state && state.addStateChangeListener) {
          state.addStateChangeListener((previous, current) => {
            if (current === 'connected') settle();
          });
        }
        """;

    private boolean navigationFeedback = true;

    private AdvancedSideNav menu;
    private Footer drawerFooter;
    private H2 viewTitle;
    protected HorizontalLayout navbarHelpers;
    private Stack<Component> viewStack = new Stack<>();
    private Map<Component, String> explicitViewTitles = new WeakHashMap<>();
    private Scroller scroller = new VScroller();
    private boolean initialized;

    public VAppLayout() {
        setPrimarySection(Section.DRAWER);
        getElement().setAttribute("nav-feedback", navigationFeedback);
    }

    @Override
    protected void onAttach(AttachEvent attachEvent) {
        super.onAttach(attachEvent);
        // Re-runs on each attach; an internal guard keeps it from stacking
        // duplicate listeners.
        getElement().executeJs(NAV_PENDING_JS);
    }

    /**
     * Enables or disables the immediate feedback on navigation from the menu
     * ("latency compensation"), enabled by default. When the user clicks a
     * menu item, the item is shown as the current one and the old view starts
     * to fade out right away, in the browser, without waiting for the server.
     * On a slow connection this tells the user that the click was registered.
     * The effect ends when the new view arrives, or when the navigation is
     * refused or goes elsewhere.
     * <p>
     * The look can be tuned with CSS: the layout and the clicked item have the
     * {@code nav-pending} attribute while the navigation is pending, and the
     * {@code --viritin-nav-pending-opacity} custom property (default 0.2) sets
     * how far the old view fades.
     * </p>
     *
     * @param navigationFeedback true to enable, false to disable
     */
    public void setNavigationFeedback(boolean navigationFeedback) {
        this.navigationFeedback = navigationFeedback;
        getElement().setAttribute("nav-feedback", navigationFeedback);
    }

    /**
     * @return true if the immediate feedback on navigation is enabled
     * @see #setNavigationFeedback(boolean)
     */
    public boolean isNavigationFeedback() {
        return navigationFeedback;
    }

    /**
     * @return a {@link Component} to show as "drawer header" or a simple string.
     */
    protected abstract Object getDrawerHeader();

    protected void addHeaderContent() {
        DrawerToggle toggle = new DrawerToggle();
        toggle.getElement().setAttribute("aria-label", "Menu toggle");

        addToNavbar(true, toggle, (Component) getViewTitle());
    }

    @Deprecated(forRemoval = true)
    protected AdvancedSideNav prepareNav() {
        return getMenu();
    }

    protected void addDrawerContent() {
        Object headerContent = getDrawerHeader();
        Component content;
        if (headerContent instanceof Component) {
            content = (Component) headerContent;
        } else {
            H1 appName = new H1(headerContent.toString());
            appName.getStyle().setMargin(VaadinCssProps.GAP_M.var());
            appName.getStyle().setFontSize("1.125rem");
            content = appName;
        }
        Header header = new Header(content);

        scroller.setContent(prepareNav());
        scroller.getStyle().setPadding(VaadinCssProps.GAP_S.var());

        addToDrawer(header, scroller, prepareDrawerFooter());
    }

    public AdvancedSideNav getMenu() {
        if(menu == null) {
            menu = new AdvancedSideNav();
        }
        return menu;
    }

    public Scroller getMenuScroller() {
        return scroller;
    }

    @Deprecated
    protected Footer prepareDrawerFooter() {
        return getDrawerFooter();
    }

    public Footer getDrawerFooter() {
        if(drawerFooter == null) {
            drawerFooter = new Footer();
        }
        return drawerFooter;
    }

    /**
     * Manually override the current view title.
     *
     * @param title the title to set
     */
    public void setViewTitle(String title) {
        getViewTitle().setText(title);
    }

    public HasText getViewTitle() {
        if(viewTitle == null) {
            viewTitle = new H2();
            viewTitle.getStyle().setFontSize("1.125rem");
            viewTitle.getStyle().setMargin("0");
        }
        return viewTitle;
    }

    protected HasComponents getNavbarHelpers() {
        if(navbarHelpers == null) {
            navbarHelpers = new HorizontalLayout();
            navbarHelpers.setAlignItems(FlexComponent.Alignment.BASELINE);
            navbarHelpers.getStyle().setPosition(Style.Position.ABSOLUTE);
            navbarHelpers.getStyle().setRight(VaadinCssProps.GAP_M.var());
            addToNavbar(true, navbarHelpers);
        }
        return navbarHelpers;
    }

    /**
     * Places a component by the view to the navbar. Components are placed to a div at the right edge.
     * The helper component is automatically cleared when navigating away from the view.
     *
     * @param component the helper component.
     */
    public void addNavbarHelper(Component component) {
        getNavbarHelpers().add(component);
    }

    /**
     * Returns the menu text for a navigation target. Override this to provide
     * i18n support. The default implementation returns the text derived from
     * annotations or class name conventions.
     *
     * @param navigationTarget the view class
     * @param defaultText the text derived by NavigationItem.getMenuTextFromClass
     * @return the text to display in the menu
     */
    protected String getMenuText(Class<?> navigationTarget, String defaultText) {
        return defaultText;
    }

    protected void updateViewTitle() {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < viewStack.size(); i++) {
            if (i > 0) {
                sb.append(" / ");
            }
            Component component = viewStack.get(i);
            if (explicitViewTitles.containsKey(component)) {
                sb.append(explicitViewTitles.get(component));
            } else {
                String defaultText = NavigationItem.getMenuTextFromClass(component.getClass());
                sb.append(getMenuText(component.getClass(), defaultText));
            }
        }
        setViewTitle(sb.toString());
    }

    @Override
    public void setContent(Component content) {
        if(navbarHelpers != null) {
            navbarHelpers.removeAll();
        }
        while (viewStack.size() > 1) {
            closeSubView();
        }
        showContent(content);
        viewStack.clear();
        viewStack.push(content);
    }

    /**
     * Places the given logical view into the {@link AppLayout} content area.
     * The default implementation delegates straight to
     * {@link AppLayout#setContent(Component)}.
     * <p>
     * This is the single point through which every view (the main view and any
     * {@link #openSubView(Component) sub view}) reaches the content area, so
     * subclasses can override it to <em>wrap or decorate</em> the content — for
     * instance to render a scroll-away page title above it on a mobile-style
     * layout. The logical view stack and the view titles keep tracking the
     * unwrapped components, so overriding this does not disturb them.
     *
     * @param content the view to show, never the wrapper
     */
    protected void showContent(Component content) {
        super.setContent(content);
    }

    public void openSubView(Component component, String viewTitle) {
        viewStack.push(component);
        if (viewTitle != null) {
            explicitViewTitles.put(component, viewTitle);
        }
        showContent(component);
        updateViewTitle();
    }

    public void openSubView(Component component) {
        openSubView(component, null);
    }

    public void closeSubView(Component component) {
        Component pop = viewStack.pop();
        if (pop != component) {
            throw new IllegalStateException();
        }
        if (pop == null) {
            throw new IllegalStateException();
        }
        explicitViewTitles.remove(pop);
        showContent(viewStack.peek());
        updateViewTitle();
    }

    public void closeSubView() {
        Component pop = viewStack.pop();
        if (pop == null) {
            throw new IllegalStateException();
        }
        explicitViewTitles.remove(pop);
        showContent(viewStack.peek());
        updateViewTitle();
    }

    @Override
    public void afterNavigation(AfterNavigationEvent event) {
        if(!initialized) {
            addDrawerContent();
            addHeaderContent();
            initialized = true;
        }
        updateViewTitle();
    }

}
