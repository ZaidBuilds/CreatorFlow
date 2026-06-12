import React, { useRef, useEffect } from 'react';
import {
  View,
  Text,
  TouchableOpacity,
  StyleSheet,
  Animated,
  Dimensions,
  Platform,
} from 'react-native';
import { useSafeAreaInsets } from 'react-native-safe-area-context';

// -----------------------------------------------------------------------------
// Type Definitions
// -----------------------------------------------------------------------------
export type TabName = 'Dashboard' | 'Content' | 'Leads' | 'Analytics' | 'Settings';

interface TabItem {
  name: TabName;
  icon: string; // Icon identifier
}

interface BottomTabProps {
  activeTab: TabName;
  onTabPress: (tabName: TabName) => void;
}

// -----------------------------------------------------------------------------
// Component Configuration
// -----------------------------------------------------------------------------
const TABS: TabItem[] = [
  { name: 'Dashboard', icon: 'home' },
  { name: 'Content', icon: 'edit' },
  { name: 'Leads', icon: 'users' },
  { name: 'Analytics', icon: 'bar-chart-2' },
  { name: 'Settings', icon: 'settings' },
];

const WINDOW_WIDTH = Dimensions.get('window').width;
const TAB_BAR_PADDING = 16;
const CONTAINER_WIDTH = WINDOW_WIDTH - TAB_BAR_PADDING * 2;
const TAB_WIDTH = CONTAINER_WIDTH / TABS.length;

// Aesthetic Colors synced with CreatorFlow's premium light palette
const COLORS = {
  background: '#FDFCFB',        // Clean Minimal vanilla off-white
  tabBarBackground: '#F7F2FA',  // Material 3 light lavender container
  activeText: '#6750A4',        // Primary M3 purple
  activeIndicator: '#E8DEF8',   // Light Accent Purple pill
  inactiveText: '#64748B',      // Slate-500 neutral
  shadowColor: '#1C1B1F',
};

export default function MinimalBottomTabBar({ activeTab, onTabPress }: BottomTabProps) {
  const insets = useSafeAreaInsets();
  const activeIndex = TABS.findIndex((t) => t.name === activeTab);
  
  // Slide animation values for the premium animated active indicator pill
  const slideAnim = useRef(new Animated.Value(activeIndex)).current;

  useEffect(() => {
    Animated.spring(slideAnim, {
      toValue: activeIndex,
      useNativeDriver: true,
      tension: 68,
      friction: 12,
    }).start();
  }, [activeIndex]);

  // Translate active index interpolation into absolute position coordinates
  const translateX = slideAnim.interpolate({
    inputRange: TABS.map((_, i) => i),
    outputRange: TABS.map((_, i) => i * TAB_WIDTH),
  });

  return (
    <View style={[styles.outerContainer, { paddingBottom: Math.max(insets.bottom, 12) }]}>
      <View style={styles.tabContainer}>
        {/* Floating animated active tab highlight pill */}
        <Animated.View
          style={[
            styles.activeIndicatorPill,
            {
              width: TAB_WIDTH - 24, // Keep breathing room inside each tab grid segment
              transform: [{ translateX }],
            },
          ]}
        />

        {/* Tab interactive option list */}
        {TABS.map((tab, index) => {
          const isActive = tab.name === activeTab;
          
          return (
            <TouchableOpacity
              key={tab.name}
              accessibilityRole="button"
              accessibilityState={{ selected: isActive }}
              accessibilityLabel={`Navigate to ${tab.name}`}
              activeOpacity={0.7}
              onPress={() => onTabPress(tab.name)}
              style={styles.tabItem}
            >
              <View style={styles.iconContainer}>
                {/* Visual Icon placeholder - replace with Lucide / Ionicons */}
                <Text
                  style={[
                    styles.iconGlyph,
                    { color: isActive ? COLORS.activeText : COLORS.inactiveText },
                  ]}
                >
                  {getIconGlyph(tab.name)}
                </Text>
              </View>
              
              <Text
                style={[
                  styles.tabLabel,
                  {
                    color: isActive ? COLORS.activeText : COLORS.inactiveText,
                    fontWeight: isActive ? '700' : '500',
                  },
                ]}
              >
                {tab.name === 'Dashboard' ? 'Home' : tab.name}
              </Text>
            </TouchableOpacity>
          );
        })}
      </View>
    </View>
  );
}

// Helper glyphs to represent icons fallback without requiring external packages installed
function getIconGlyph(tab: TabName): string {
  switch (tab) {
    case 'Dashboard': return '⌂';
    case 'Content': return '✎';
    case 'Leads': return '👥';
    case 'Analytics': return '📊';
    case 'Settings': return '⚙';
    default: return '•';
  }
}

// -----------------------------------------------------------------------------
// Styles
// -----------------------------------------------------------------------------
const styles = StyleSheet.create({
  outerContainer: {
    backgroundColor: COLORS.background,
    borderTopWidth: 1,
    borderTopColor: '#F1F5F9',
    paddingTop: 12,
    position: 'absolute',
    bottom: 0,
    left: 0,
    right: 0,
  },
  tabContainer: {
    flexDirection: 'row',
    height: 64,
    backgroundColor: COLORS.tabBarBackground,
    borderRadius: 24,
    marginHorizontal: TAB_BAR_PADDING,
    alignItems: 'center',
    justifyContent: 'space-between',
    paddingHorizontal: 12,
    position: 'relative',
    
    // Smooth shadow for standard Material elevation
    ...Platform.select({
      ios: {
        shadowColor: COLORS.shadowColor,
        shadowOffset: { width: 0, height: 6 },
        shadowOpacity: 0.08,
        shadowRadius: 10,
      },
      android: {
        elevation: 6,
      },
    }),
  },
  activeIndicatorPill: {
    position: 'absolute',
    left: 12, // Align precisely inside parent horizontal grid limits
    height: 48,
    backgroundColor: COLORS.activeIndicator,
    borderRadius: 16,
  },
  tabItem: {
    flex: 1,
    alignItems: 'center',
    justifyContent: 'center',
    height: '100%',
    zIndex: 2,
  },
  iconContainer: {
    height: 24,
    alignItems: 'center',
    justifyContent: 'center',
    marginBottom: 2,
  },
  iconGlyph: {
    fontSize: 20,
    lineHeight: 22,
    textAlign: 'center',
    fontFamily: Platform.select({ ios: 'System', android: 'sans-serif' }),
  },
  tabLabel: {
    fontSize: 10,
    letterSpacing: 0.2,
    textAlign: 'center',
  },
});
