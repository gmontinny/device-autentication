// Este é um teste básico de widget Flutter.
//
// Para realizar uma interação com um widget no seu teste, use o WidgetTester
// utilitário no pacote flutter_test. Por exemplo, você pode enviar gestos de toque e rolagem.
// Você também pode usar o WidgetTester para encontrar widgets filhos na árvore de widgets,
// ler texto e verificar se os valores das propriedades do widget estão corretos.

import 'package:flutter/material.dart';
import 'package:flutter_test/flutter_test.dart';

import 'package:tv_device_flow/main.dart';

void main() {
  testWidgets('Teste de incremento do contador', (WidgetTester tester) async {
    // Constrói nosso app e dispara um frame.
    await tester.pumpWidget(const MyApp());

    // Verifica que nosso contador começa em 0.
    expect(find.text('0'), findsOneWidget);
    expect(find.text('1'), findsNothing);

    // Toca no ícone '+' e dispara um frame.
    await tester.tap(find.byIcon(Icons.add));
    await tester.pump();

    // Verifica que nosso contador foi incrementado.
    expect(find.text('0'), findsNothing);
    expect(find.text('1'), findsOneWidget);
  });
}
