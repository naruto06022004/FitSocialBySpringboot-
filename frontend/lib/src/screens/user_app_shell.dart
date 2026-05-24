import 'package:flutter/material.dart';

import '../api/api_client.dart';
import '../auth/auth_repository.dart';
import '../models/fitnet_user.dart';
import '../ui/fitnet_chrome.dart';
import '../ui/fitnet_header.dart';
import '../ui/fitnet_mobile_top_bar.dart';
import 'chat/chat_conversations_screen.dart';
import 'friends_screen.dart';
import 'home_screen.dart';
import 'market_screen.dart';
import 'nearby_gyms_screen.dart';
import 'note_nodes_screen.dart';
import 'profile_screen.dart';

class UserAppShell extends StatefulWidget {
  const UserAppShell({
    super.key,
    required this.api,
    required this.me,
    required this.authRepository,
    required this.onLoggedOut,
  });

  final ApiClient api;
  final FitnetUser me;
  final AuthRepository authRepository;
  final VoidCallback onLoggedOut;

  @override
  State<UserAppShell> createState() => _UserAppShellState();
}

class _UserAppShellState extends State<UserAppShell> {
  int _tabIndex = 0;
  bool _hasNotifications = true;
  final TextEditingController _searchCtrl = TextEditingController();

  @override
  void initState() {
    super.initState();
    _searchCtrl.addListener(() {
      if (mounted) {
        setState(() {});
      }
    });
  }

  @override
  void dispose() {
    _searchCtrl.dispose();
    super.dispose();
  }

  Future<void> _logout() async {
    await widget.authRepository.logout();
    widget.onLoggedOut();
  }

  void _submitSearch(String query) {
    final q = query.trim();
    if (q.isEmpty) return;
    ScaffoldMessenger.of(context).showSnackBar(
      SnackBar(content: Text('Tìm kiếm: $q (demo)')),
    );
  }

  Widget _fitnetChromePage(BuildContext routeContext, Widget body) {
    return FitnetChrome(
      me: widget.me,
      selectedTabIndex: -1,
      hasNotifications: _hasNotifications,
      searchController: _searchCtrl,
      onTabSelected: (i) {
        Navigator.of(routeContext).popUntil((r) => r.isFirst);
        setState(() => _tabIndex = i);
      },
      onSearchSubmitted: _submitSearch,
      onMessenger: () {
        final nav = Navigator.of(routeContext);
        if (nav.canPop()) {
          nav.maybePop();
        }
      },
      onNotifications: () {
        Navigator.of(routeContext).popUntil((r) => r.isFirst);
        _openNotifications();
      },
      onProfile: () {
        Navigator.of(routeContext).popUntil((r) => r.isFirst);
        _openProfilePage();
      },
      body: body,
    );
  }

  void _pushFitnetPage(BuildContext navigatorContext, Widget page) {
    Navigator.of(navigatorContext).push<void>(
      MaterialPageRoute<void>(
        builder: (routeContext) => _fitnetChromePage(routeContext, page),
      ),
    );
  }

  void _replaceFitnetPage(BuildContext navigatorContext, Widget page) {
    Navigator.of(navigatorContext).pushReplacement(
      MaterialPageRoute<void>(
        builder: (routeContext) => _fitnetChromePage(routeContext, page),
      ),
    );
  }

  void _openMessenger() {
    _pushFitnetPage(
      context,
      ChatConversationsScreen(
        api: widget.api,
        me: widget.me,
        pushChrome: _pushFitnetPage,
        replaceChrome: _replaceFitnetPage,
      ),
    );
  }

  void _openNearbyGyms() {
    _pushFitnetPage(
      context,
      NearbyGymsScreen(api: widget.api),
    );
  }

  void _openNotifications() {
    setState(() => _hasNotifications = false);
    showModalBottomSheet<void>(
      context: context,
      showDragHandle: true,
      builder: (_) {
        return ListView(
          padding: const EdgeInsets.all(12),
          children: const [
            ListTile(
              leading: Icon(Icons.notifications),
              title: Text('Thông báo (demo)'),
              subtitle: Text('Hiện chưa có API thông báo.'),
            ),
          ],
        );
      },
    );
  }

  void _openProfilePage() {
    Navigator.of(context).push<void>(
      MaterialPageRoute<void>(
        builder: (ctx) => ProfileScreen(
          api: widget.api,
          me: widget.me,
          authRepository: widget.authRepository,
          onLoggedOut: () {
            Navigator.of(ctx).popUntil((route) => route.isFirst);
            _logout();
          },
        ),
      ),
    );
  }

  @override
  Widget build(BuildContext context) {
    final width = MediaQuery.sizeOf(context).width;
    final isMobile = width < 720;

    final pages = [
      HomeScreen(
        api: widget.api,
        me: widget.me,
        onOpenNearbyGyms: _openNearbyGyms,
      ),
      FriendsScreen(api: widget.api),
      MarketScreen(api: widget.api),
    ];

    if (isMobile) {
      return Scaffold(
        backgroundColor: const Color(0xFFF5F7FA),
        appBar: FitnetMobileTopBar(
          me: widget.me,
          searchController: _searchCtrl,
          onSearchSubmitted: _submitSearch,
          hasNotifications: _hasNotifications,
          onMessenger: _openMessenger,
          onNotifications: _openNotifications,
          onProfile: _openProfilePage,
        ),
        body: IndexedStack(index: _tabIndex, children: pages),
        floatingActionButtonLocation: FloatingActionButtonLocation.centerDocked,
        floatingActionButton: FloatingActionButton(
          heroTag: 'note_nodes_fab',
          onPressed: () => _pushFitnetPage(context, const NoteNodesScreen()),
          child: const Icon(Icons.note_alt_outlined),
        ),
        bottomNavigationBar: BottomAppBar(
          shape: const CircularNotchedRectangle(),
          notchMargin: 8,
          child: SizedBox(
            height: 64,
            child: Row(
              mainAxisAlignment: MainAxisAlignment.spaceAround,
              children: [
                _MobileNavItem(
                  selected: _tabIndex == 0,
                  icon: Icons.home_outlined,
                  selectedIcon: Icons.home,
                  label: 'Home',
                  onTap: () => setState(() => _tabIndex = 0),
                ),
                _MobileNavItem(
                  selected: _tabIndex == 1,
                  icon: Icons.people_outline,
                  selectedIcon: Icons.people,
                  label: 'Bạn bè',
                  onTap: () => setState(() => _tabIndex = 1),
                ),
                const SizedBox(width: 48),
                _MobileNavItem(
                  selected: _tabIndex == 2,
                  icon: Icons.storefront_outlined,
                  selectedIcon: Icons.storefront,
                  label: 'Market',
                  onTap: () => setState(() => _tabIndex = 2),
                ),
                _MobileNavItem(
                  selected: false,
                  icon: Icons.person_outline,
                  selectedIcon: Icons.person,
                  label: 'Cá nhân',
                  onTap: _openProfilePage,
                ),
              ],
            ),
          ),
        ),
      );
    }

    return Scaffold(
      backgroundColor: const Color(0xFFF5F7FA),
      appBar: FitnetHeader(
        me: widget.me,
        selectedTabIndex: _tabIndex,
        hasNotifications: _hasNotifications,
        searchController: _searchCtrl,
        onTabSelected: (i) => setState(() => _tabIndex = i),
        onSearchSubmitted: _submitSearch,
        onMessenger: _openMessenger,
        onNotifications: _openNotifications,
        onProfile: _openProfilePage,
      ),
      body: IndexedStack(
        index: _tabIndex,
        children: pages,
      ),
    );
  }
}

class _MobileNavItem extends StatelessWidget {
  const _MobileNavItem({
    required this.selected,
    required this.icon,
    required this.selectedIcon,
    required this.label,
    required this.onTap,
  });

  final bool selected;
  final IconData icon;
  final IconData selectedIcon;
  final String label;
  final VoidCallback onTap;

  @override
  Widget build(BuildContext context) {
    final theme = Theme.of(context);
    final color = selected ? theme.colorScheme.primary : theme.colorScheme.onSurfaceVariant;

    return InkWell(
      onTap: onTap,
      splashColor: Colors.transparent,
      highlightColor: Colors.transparent,
      child: SizedBox(
        width: 72,
        child: Column(
          mainAxisAlignment: MainAxisAlignment.center,
          mainAxisSize: MainAxisSize.min,
          children: [
            Icon(selected ? selectedIcon : icon, color: color),
            const SizedBox(height: 4),
            Text(
              label,
              maxLines: 1,
              overflow: TextOverflow.ellipsis,
              style: theme.textTheme.labelSmall?.copyWith(
                color: color,
                fontWeight: selected ? FontWeight.w700 : FontWeight.w600,
              ),
            ),
          ],
        ),
      ),
    );
  }
}
