public class FizzBuzz { // クラス（プログラムをまとめる単位）の名前です。
    public static void main(String[] args) { // main（実行開始地点）から処理が始まります。
        for (int number = 1; number <= 100; number++) { // 1から100まで、number（今の数）を1ずつ増やします。
            if (number % 3 == 0 && number % 5 == 0) { // %（割った余り）で3と5の両方で割り切れるか調べます。
                System.out.println("FizzBuzz"); // 両方で割り切れるときFizzBuzzを表示します。
            } else if (number % 3 == 0) { // 3で割り切れるか調べます。
                System.out.println("Fizz"); // 3で割り切れるときFizzを表示します。
            } else if (number % 5 == 0) { // 5で割り切れるか調べます。
                System.out.println("Buzz"); // 5で割り切れるときBuzzを表示します。
            } else { // どちらでも割り切れないときはこちらを実行します。
                System.out.println(number); // 今の数をそのまま表示します。
            } // 条件による分かれ道はここまでです。
        } // 繰り返しはここまでです。
    } // mainの処理はここまでです。
} // FizzBuzzクラスはここまでです。
