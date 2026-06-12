import React, { useState } from 'react';
import {
  View,
  Text,
  StyleSheet,
  TouchableOpacity,
  FlatList,
  Platform,
  Dimensions,
} from 'react-native';
import { useSafeAreaInsets } from 'react-native-safe-area-context';

// -----------------------------------------------------------------------------
// Type Definitions & Interfaces
// -----------------------------------------------------------------------------
export interface TaskItem {
  id: string;
  leadName: string;
  stepNumber: number;
  channel: 'Email' | 'WhatsApp' | 'LinkedIn' | 'DM' | 'Other';
  previewText: string;
}

interface StatCardProps {
  title: string;
  value: string;
  containerColor: string;
  textColor: string;
  icon: string;
}

interface QuickActionProps {
  label: string;
  icon: string;
  onPress: () => void;
}

// -----------------------------------------------------------------------------
// Color Palette (CreatorFlow Light Lavender Minimalist Identity)
// -----------------------------------------------------------------------------
const COLORS = {
  background: '#FDFCFB',        // Minimal cream/vanilla off-white
  surfaceCard: '#FFFFFF',       // Card white
  cardBorder: '#F1F5F9',        // Light slate borders
  textMain: '#1C1B1F',          // Deep charcoal text
  textSecond: '#64748B',        // Neutral slate details
  primaryPurple: '#6750A4',     // Primary M3 Accent Purple
  primaryBgLight: '#F3E8FF',    // Highlight lavender background
  pillDone: '#10B981',          // Success emerald 
  pillDoneBg: '#D1FAE5',        
  pillSkip: '#EF4444',          // Danger reddish
  pillSkipBg: '#FEE2E2',
  
  // Custom stat categories matched with Android colors
  colorPosts: '#EADDFF',
  colorPostsText: '#21005D',
  colorLeads: '#D0E4FF',
  colorLeadsText: '#001D36',
  colorTasks: '#F2B8B5',
  colorTasksText: '#601410',
};

const WINDOW_WIDTH = Dimensions.get('window').width;
const GRID_PADDING = 24;

export default function CreatorDashboardScreen() {
  const insets = useSafeAreaInsets();

  // -----------------------------------------------------------------------------
  // Mock State & Dynamic Aggregations
  // -----------------------------------------------------------------------------
  const [stats, setStats] = useState({
    postsCreated: 12,
    leadsAcquired: 48,
  });

  const [tasks, setTasks] = useState<TaskItem[]>([
    {
      id: '1',
      leadName: 'Alex Rivers',
      stepNumber: 1,
      channel: 'LinkedIn',
      previewText: 'Reach out to introduce our content auditing engine and ask for feedback.',
    },
    {
      id: '2',
      leadName: 'Jessica Chen',
      stepNumber: 3,
      channel: 'Email',
      previewText: 'Send the structured proposal follow-up document.',
    },
    {
      id: '3',
      leadName: 'Marcus Brodie',
      stepNumber: 2,
      channel: 'WhatsApp',
      previewText: 'Confirm timing for our upcoming intro strategy call booked yesterday.',
    },
    {
      id: '4',
      leadName: 'Sarah Jenkins',
      stepNumber: 1,
      channel: 'DM',
      previewText: 'Comment reply outreach thanking her for the recent reaction on our post.',
    },
  ]);

  const handleMarkDone = (id: string) => {
    setTasks((prev) => prev.filter((t) => t.id !== id));
    // Optionally increment complete stats or logging output
  };

  const handleSkip = (id: string) => {
    setTasks((prev) => prev.filter((t) => t.id !== id));
  };

  // -----------------------------------------------------------------------------
  // Sub-Components
  // -----------------------------------------------------------------------------
  const StatCard = ({ title, value, containerColor, textColor, icon }: StatCardProps) => (
    <View style={[styles.statCard, { backgroundColor: containerColor }]}>
      <Text style={[styles.statValue, { color: textColor }]}>{value}</Text>
      <View style={styles.statFooter}>
        <Text style={[styles.statIcon, { color: textColor }]}>{icon}</Text>
        <Text style={[styles.statTitle, { color: textColor }]} numberOfLines={1}>
          {title.toUpperCase()}
        </Text>
      </View>
    </View>
  );

  const QuickActionButton = ({ label, icon, onPress }: QuickActionProps) => (
    <TouchableOpacity
      activeOpacity={0.7}
      onPress={onPress}
      style={styles.quickActionBtn}
    >
      <Text style={styles.quickActionIcon}>{icon}</Text>
      <Text style={styles.quickActionLabel}>{label}</Text>
    </TouchableOpacity>
  );

  return (
    <View style={[styles.container, { paddingTop: Math.max(insets.top, 16) }]}>
      {/* Header section */}
      <View style={styles.header}>
        <View>
          <Text style={styles.greeting}>Hi, Zaid 👋</Text>
          <Text style={styles.subtext}>Your content & outreach dashboard</Text>
        </View>
        <View style={styles.avatar}>
          <Text style={styles.avatarText}>Z</Text>
        </View>
      </View>

      {/* Main Scroll Content */}
      <FlatList
        data={tasks}
        keyExtractor={(item) => item.id}
        contentContainerStyle={styles.scrollContainer}
        showsVerticalScrollIndicator={false}
        ListHeaderComponent={
          <View>
            {/* Dynamic Metric cards rows */}
            <View style={styles.statsRow}>
              <StatCard
                title="Posts"
                value={stats.postsCreated.toString()}
                containerColor={COLORS.colorPosts}
                textColor={COLORS.colorPostsText}
                icon="✍️"
              />
              <StatCard
                title="Leads"
                value={stats.leadsAcquired.toString()}
                containerColor={COLORS.colorLeads}
                textColor={COLORS.colorLeadsText}
                icon="👥"
              />
              <StatCard
                title="Tasks"
                value={tasks.length.toString()}
                containerColor={COLORS.colorTasks}
                textColor={COLORS.colorTasksText}
                icon="📊"
              />
            </View>

            {/* Quick action section wrapper */}
            <Text style={styles.sectionHeader}>Quick Actions</Text>
            <View style={styles.quickActionGrid}>
              <QuickActionButton
                label="Draft Post"
                icon="📝"
                onPress={() => alert('New draft draft sequence spawned.')}
              />
              <QuickActionButton
                label="New Lead"
                icon="👤"
                onPress={() => alert('CRM Lead setup prompt opened.')}
              />
              <QuickActionButton
                label="Planner"
                icon="📅"
                onPress={() => alert('Opening editorial planner.')}
              />
            </View>

            {/* Dynamic Outreach Task list header */}
            <View style={styles.listHeaderRow}>
              <Text style={styles.sectionHeader}>Outreach Due Today</Text>
              <Text style={styles.viewAllText}>Active Pipeline</Text>
            </View>
          </View>
        }
        ListEmptyComponent={
          <View style={styles.emptyContainer}>
            <Text style={styles.emptyIcon}>🎉</Text>
            <Text style={styles.emptyTitle}>Inboxes completely processed!</Text>
            <Text style={styles.emptySubtitle}>
              No pending outreach steps remaining. Keep generating content to attract new leads.
            </Text>
          </View>
        }
        renderItem={({ item }) => (
          <View style={styles.taskCard}>
            <View style={styles.taskMetaHeader}>
              <View style={styles.leadInfoContainer}>
                <View
                  style={[
                    styles.channelPill,
                    {
                      backgroundColor:
                        item.channel === 'LinkedIn' ? '#EFF6FF' :
                        item.channel === 'Email' ? '#FEE2E2' :
                        item.channel === 'WhatsApp' ? '#EFFDF5' : '#F1F5F9',
                    },
                  ]}
                >
                  <Text
                    style={[
                      styles.channelPillText,
                      {
                        color:
                          item.channel === 'LinkedIn' ? '#2563EB' :
                          item.channel === 'Email' ? '#DC2626' :
                          item.channel === 'WhatsApp' ? '#059669' : '#64748B',
                      },
                    ]}
                  >
                    {item.channel}
                  </Text>
                </View>
                <Text style={styles.leadName}>{item.leadName}</Text>
              </View>
              <Text style={styles.stepCount}>Step {item.stepNumber}</Text>
            </View>

            <Text style={styles.taskPreview} numberOfLines={2}>
              {item.previewText}
            </Text>

            {/* Action buttons row with touch target requirements */}
            <View style={styles.taskActionRow}>
              <TouchableOpacity
                activeOpacity={0.7}
                onPress={() => handleSkip(item.id)}
                style={[styles.actionBtn, styles.btnSkip]}
              >
                <Text style={styles.btnSkipText}>Skip</Text>
              </TouchableOpacity>

              <TouchableOpacity
                activeOpacity={0.7}
                onPress={() => handleMarkDone(item.id)}
                style={[styles.actionBtn, styles.btnDone]}
              >
                <Text style={styles.btnDoneText}>Mark Complete</Text>
              </TouchableOpacity>
            </View>
          </View>
        )}
      />
    </View>
  );
}

// Helper icons mapping fallback glyph strings
const styles = StyleSheet.create({
  container: {
    flex: 1,
    backgroundColor: COLORS.background,
  },
  header: {
    flexDirection: 'row',
    justifyContent: 'space-between',
    alignment: 'center',
    paddingHorizontal: GRID_PADDING,
    paddingVertical: 16,
  },
  greeting: {
    fontSize: 24,
    fontWeight: '800',
    color: COLORS.textMain,
  },
  subtext: {
    fontSize: 13,
    color: COLORS.textSecond,
    marginTop: 2,
  },
  avatar: {
    width: 44,
    height: 44,
    borderRadius: 22,
    backgroundColor: '#EFF6FF',
    alignItems: 'center',
    justifyContent: 'center',
  },
  avatarText: {
    fontSize: 16,
    fontWeight: '700',
    color: '#2563EB',
  },
  scrollContainer: {
    paddingBottom: 110, // Avoid bottom-navigation overlaps
  },
  statsRow: {
    flexDirection: 'row',
    justifyContent: 'space-between',
    paddingHorizontal: GRID_PADDING,
    marginTop: 10,
    gap: 10,
  },
  statCard: {
    flex: 1,
    borderRadius: 20,
    paddingVertical: 18,
    paddingHorizontal: 12,
    alignItems: 'center',
    justifyContent: 'center',
  },
  statValue: {
    fontSize: 26,
    fontWeight: '800',
    marginBottom: 4,
  },
  statFooter: {
    flexDirection: 'row',
    alignItems: 'center',
    justifyContent: 'center',
    gap: 4,
  },
  statIcon: {
    fontSize: 10,
  },
  statTitle: {
    fontSize: 9,
    fontWeight: '700',
    letterSpacing: 0.5,
  },
  sectionHeader: {
    fontSize: 16,
    fontWeight: '800',
    color: COLORS.textMain,
    paddingHorizontal: GRID_PADDING,
    marginTop: 28,
    marginBottom: 12,
  },
  quickActionGrid: {
    flexDirection: 'row',
    justifyContent: 'space-between',
    paddingHorizontal: GRID_PADDING,
    gap: 12,
  },
  quickActionBtn: {
    flex: 1,
    height: 76,
    borderRadius: 20,
    backgroundColor: COLORS.surfaceCard,
    borderWidth: 1,
    borderColor: COLORS.cardBorder,
    alignItems: 'center',
    justifyContent: 'center',
    padding: 8,
    // Soft drop shadow
    ...Platform.select({
      ios: {
        shadowColor: COLORS.textMain,
        shadowOffset: { width: 0, height: 2 },
        shadowOpacity: 0.04,
        shadowRadius: 6,
      },
      android: {
        elevation: 2,
      },
    }),
  },
  quickActionIcon: {
    fontSize: 20,
    marginBottom: 6,
  },
  quickActionLabel: {
    fontSize: 11,
    fontWeight: '600',
    color: COLORS.textMain,
  },
  listHeaderRow: {
    flexDirection: 'row',
    justifyContent: 'space-between',
    alignItems: 'flex-end',
    paddingRight: GRID_PADDING,
  },
  viewAllText: {
    fontSize: 13,
    fontWeight: '700',
    color: COLORS.primaryPurple,
    marginBottom: 12,
  },
  emptyContainer: {
    backgroundColor: COLORS.surfaceCard,
    borderWidth: 1,
    borderColor: COLORS.cardBorder,
    borderRadius: 24,
    marginHorizontal: GRID_PADDING,
    marginTop: 10,
    padding: 32,
    alignItems: 'center',
    justifyContent: 'center',
  },
  emptyIcon: {
    fontSize: 40,
    marginBottom: 12,
  },
  emptyTitle: {
    fontSize: 15,
    fontWeight: '700',
    color: COLORS.textMain,
    marginBottom: 6,
    textAlign: 'center',
  },
  emptySubtitle: {
    fontSize: 12,
    color: COLORS.textSecond,
    lineHeight: 18,
    textAlign: 'center',
  },
  taskCard: {
    backgroundColor: COLORS.surfaceCard,
    borderWidth: 1,
    borderColor: COLORS.cardBorder,
    borderRadius: 24,
    marginHorizontal: GRID_PADDING,
    marginVertical: 6,
    padding: 16,
    // Soft drop shadow
    ...Platform.select({
      ios: {
        shadowColor: COLORS.textMain,
        shadowOffset: { width: 0, height: 4 },
        shadowOpacity: 0.03,
        shadowRadius: 8,
      },
      android: {
        elevation: 3,
      },
    }),
  },
  taskMetaHeader: {
    flexDirection: 'row',
    justifyContent: 'space-between',
    alignItems: 'center',
    marginBottom: 10,
  },
  leadInfoContainer: {
    flexDirection: 'row',
    alignItems: 'center',
    gap: 8,
  },
  channelPill: {
    paddingHorizontal: 8,
    paddingVertical: 3,
    borderRadius: 8,
  },
  channelPillText: {
    fontSize: 10,
    fontWeight: '700',
  },
  leadName: {
    fontSize: 15,
    fontWeight: '700',
    color: COLORS.textMain,
  },
  stepCount: {
    fontSize: 11,
    fontWeight: '700',
    color: COLORS.textSecond,
    backgroundColor: '#F1F5F9',
    paddingHorizontal: 6,
    paddingVertical: 2,
    borderRadius: 6,
  },
  taskPreview: {
    fontSize: 12,
    color: COLORS.textSecond,
    lineHeight: 18,
    marginBottom: 16,
  },
  taskActionRow: {
    flexDirection: 'row',
    justifyContent: 'flex-end',
    gap: 10,
  },
  actionBtn: {
    height: 38,
    borderRadius: 12,
    alignItems: 'center',
    justifyContent: 'center',
    paddingHorizontal: 16,
  },
  btnSkip: {
    backgroundColor: COLORS.pillSkipBg,
  },
  btnSkipText: {
    color: COLORS.pillSkip,
    fontSize: 12,
    fontWeight: '700',
  },
  btnDone: {
    backgroundColor: COLORS.primaryPurple,
  },
  btnDoneText: {
    color: '#FFFFFF',
    fontSize: 12,
    fontWeight: '700',
  },
});
