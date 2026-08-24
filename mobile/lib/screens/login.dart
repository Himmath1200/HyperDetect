import 'package:flutter/material.dart';

import '../services.dart';
import '../theme.dart';
import 'widgets.dart';

/// Gateway — a port of `web/src/app/login/page.tsx` and `register/page.tsx`.
///
/// The gateway wash and the blueprint grid come straight from the console's
/// `gateway-wash` and `.grid-backdrop`, so the first screen an operator sees is
/// the same on every client.
class LoginScreen extends StatefulWidget {
  const LoginScreen({super.key});

  @override
  State<LoginScreen> createState() => _LoginScreenState();
}

class _LoginScreenState extends State<LoginScreen> {
  final _email = TextEditingController();
  final _password = TextEditingController();
  final _name = TextEditingController();
  final _org = TextEditingController();

  bool registering = false;
  bool busy = false;
  String? error;
  String? notice;

  @override
  void dispose() {
    _email.dispose();
    _password.dispose();
    _name.dispose();
    _org.dispose();
    super.dispose();
  }

  Future<void> _submit() async {
    setState(() {
      busy = true;
      error = null;
      notice = null;
    });

    final state = AppScope.of(context);
    final failure = registering
        ? await state.register(
            _name.text, _email.text, _password.text, _org.text)
        : await state.signIn(_email.text, _password.text);

    if (!mounted) return;
    setState(() {
      busy = false;
      error = failure;
    });
  }

  Future<void> _reset() async {
    final failure = await AppScope.of(context).resetPassword(_email.text);
    if (!mounted) return;
    setState(() {
      error = failure;
      notice =
          failure == null ? 'Reset link sent to ${_email.text.trim()}.' : null;
    });
  }

  @override
  Widget build(BuildContext context) {
    final c = SpectraColors.of(context);

    return Scaffold(
      body: Container(
        decoration: BoxDecoration(
          gradient: RadialGradient(
            center: const Alignment(0, -0.3),
            radius: 1.1,
            colors: c.isDark
                ? const [
                    Color(0xFF0E2630),
                    Color(0xFF0A0A12),
                    Spectra.voidBlack,
                  ]
                : const [
                    Color(0xFFDFF1F4),
                    Spectra.lAbyss,
                    Color(0xFFEEF1F6),
                  ],
            stops: const [0, 0.55, 1],
          ),
        ),
        child: CustomPaint(
          painter: _GridBackdrop(c.cyan.withValues(alpha: 0.05)),
          child: SafeArea(
            child: Center(
              child: SingleChildScrollView(
                padding:
                    const EdgeInsets.symmetric(horizontal: 24, vertical: 40),
                child: ConstrainedBox(
                  constraints: const BoxConstraints(maxWidth: 420),
                  child: Column(
                    crossAxisAlignment: CrossAxisAlignment.stretch,
                    children: [
                      Row(
                        children: [
                          Icon(Icons.grid_view, color: c.cyan, size: 24),
                          const SizedBox(width: 10),
                          Text('SPECTRA_AI',
                              style: TextStyle(
                                color: c.cyan,
                                fontSize: 17,
                                fontWeight: FontWeight.w900,
                                letterSpacing: 2.6,
                              )),
                        ],
                      ),
                      const SizedBox(height: 32),
                      Text(
                          registering
                              ? 'Register operator'
                              : 'Operator sign-in',
                          style: titleStyle(c)),
                      const SizedBox(height: 12),
                      Text(
                        'Hyperspectral anomaly detection. Scans sync with the '
                        'web console under the same account.',
                        style: bodyStyle(c),
                      ),
                      const SizedBox(height: 32),

                      if (registering) ...[
                        SField(
                            label: 'Identity designation', controller: _name),
                        const SizedBox(height: 18),
                        SField(
                            label: 'Organisation',
                            controller: _org,
                            hint: 'Optional'),
                        const SizedBox(height: 18),
                      ],

                      SField(
                        label: 'Email terminal',
                        controller: _email,
                        keyboardType: TextInputType.emailAddress,
                        hint: 'operator@organisation.com',
                      ),
                      const SizedBox(height: 18),
                      SField(
                        label: 'Access key',
                        controller: _password,
                        obscure: true,
                        onSubmitted: (_) => busy ? null : _submit(),
                      ),

                      if (error != null) ...[
                        const SizedBox(height: 20),
                        Notice(error!,
                            accent: Accent.alert, icon: Icons.error_outline),
                      ],
                      if (notice != null) ...[
                        const SizedBox(height: 20),
                        Notice(notice!,
                            accent: Accent.ok,
                            icon: Icons.check_circle_outline),
                      ],

                      const SizedBox(height: 28),
                      SButton(
                        label: registering ? 'Create account' : 'Sign in',
                        gradient: true,
                        loading: busy,
                        expand: true,
                        onPressed: _submit,
                      ),

                      const SizedBox(height: 20),
                      Center(
                        child: TextButton(
                          onPressed: busy
                              ? null
                              : () => setState(() {
                                    registering = !registering;
                                    error = null;
                                    notice = null;
                                  }),
                          child: Text(
                            registering
                                ? 'Already registered? Sign in'
                                : 'No account? Register',
                            style: TextStyle(color: c.cyan, fontSize: 13),
                          ),
                        ),
                      ),
                      if (!registering)
                        Center(
                          child: TextButton(
                            onPressed: busy ? null : _reset,
                            child: Text('Forgot your access key?',
                                style: TextStyle(
                                    color: c.inkFaint, fontSize: 12)),
                          ),
                        ),
                    ],
                  ),
                ),
              ),
            ),
          ),
        ),
      ),
    );
  }
}

/// The faint blueprint grid behind the gateway — the console's
/// `.grid-backdrop`, 42px pitch.
class _GridBackdrop extends CustomPainter {
  final Color color;
  const _GridBackdrop(this.color);

  @override
  void paint(Canvas canvas, Size size) {
    final paint = Paint()
      ..color = color
      ..strokeWidth = 1;
    const pitch = 42.0;
    for (var x = 0.0; x < size.width; x += pitch) {
      canvas.drawLine(Offset(x, 0), Offset(x, size.height), paint);
    }
    for (var y = 0.0; y < size.height; y += pitch) {
      canvas.drawLine(Offset(0, y), Offset(size.width, y), paint);
    }
  }

  @override
  bool shouldRepaint(_GridBackdrop old) => old.color != color;
}
