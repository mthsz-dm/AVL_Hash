import java.util.Comparator;
import java.util.NoSuchElementException;

/**
 * Árvore binária de busca balanceada AVL. Herda da ABB a pesquisa, o percurso e a medição;
 * a inserção e a remoção reaproveitam os métodos da ABB e rebalanceiam cada subárvore
 * no retorno da recursão.
 *
 * Por que o balanceamento acontece em todos os nós do caminho, e não só na raiz?
 * Uma inserção ou remoção altera a altura de todas as subárvores ao longo do caminho
 * percorrido da raiz até o ponto em que o nó foi inserido ou retirado. Qualquer um desses
 * nós (não só a raiz) pode passar a ter fator de balanceamento 2 ou -2, e as rotações
 * precisam ser aplicadas exatamente no nó mais baixo que ficou desbalanceado, pois são
 * operações locais que só corrigem diferenças de altura de no máximo 2 entre os filhos.
 * Balancear apenas a raiz deixaria subárvores internas desbalanceadas (e com alturas
 * desatualizadas), e a árvore poderia degenerar como na ABB comum. Como os métodos
 * recursivos da ABB chamam inserir/remover/removerNoAntecessor por despacho dinâmico,
 * a versão sobrescrita da AVL é executada em cada nível da recursão: na volta da
 * recursão, cada nó do caminho, de baixo para cima, tem sua altura atualizada e é
 * balanceado, até chegar à raiz.
 */
public class AVL<K, V> extends ABB<K, V> {

	/**
	 * Construtor da classe.
	 * Cria uma árvore AVL vazia que organiza os elementos pela ordem natural das chaves.
	 */
	public AVL() {
		super();
	}

	/**
	 * Construtor da classe.
	 * Cria uma árvore AVL vazia.
	 *
	 * @param comparador o comparador a ser utilizado para organizar os elementos da árvore.
	 */
	public AVL(Comparator<K> comparador) {
		super(comparador);
	}

	/**
	 * Método recursivo responsável por adicionar um item à árvore.
	 *
	 * @param raizArvore raiz da árvore ou subárvore em que o item será adicionado.
	 * @param chave      chave do item que deverá ser adicionado à árvore.
	 * @param item       item que deverá ser adicionado à árvore.
	 * @return a raiz atualizada da árvore ou subárvore balanceada AVL em que o item
	 *         foi adicionado.
	 */
	@Override
	protected No<K, V> inserir(No<K, V> raizArvore, K chave, V item) {
		return balancear(super.inserir(raizArvore, chave, item));
	}

	/**
	 * Método recursivo responsável por localizar na árvore ou subárvore o
	 * antecessor do nó que deverá ser retirado.
	 *
	 * @param itemRetirar referência ao nó que armazena o item que deverá ser
	 *                    retirado da árvore.
	 * @param raizArvore  raiz da árvore ou subárvore em que o antecessor do nó que
	 *                    deverá ser retirado deverá ser localizado.
	 * @return a raiz atualizada da árvore ou subárvore balanceada AVL após a
	 *         remoção do antecessor do nó que foi retirado da árvore.
	 */
	@Override
	protected No<K, V> removerNoAntecessor(No<K, V> itemRetirar, No<K, V> raizArvore) {
		return balancear(super.removerNoAntecessor(itemRetirar, raizArvore));
	}

	/**
	 * Método recursivo responsável por localizar um item na árvore e retirá-lo da
	 * árvore.
	 *
	 * @param raizArvore   raiz da árvore ou subárvore da qual o item será retirado.
	 * @param chaveRemover chave do item que deverá ser localizado e removido da
	 *                     árvore.
	 * @return a raiz atualizada da árvore ou subárvore balanceada AVL da qual o
	 *         item foi retirado.
	 */
	@Override
	protected No<K, V> remover(No<K, V> raizArvore, K chaveRemover) {
		return balancear(super.remover(raizArvore, chaveRemover));
	}

	/**
	 * Retorna uma lista com os itens cujas chaves estão no intervalo [deOnde, ateOnde],
	 * em ordem crescente de chave. Subárvores inteiramente fora do intervalo não
	 * são visitadas.
	 *
	 * @param deOnde  início do intervalo (inclusive).
	 * @param ateOnde fim do intervalo (inclusive).
	 * @return lista com os itens do intervalo, em ordem crescente de chave (vazia,
	 *         se não houver itens).
	 * @throws IllegalArgumentException caso deOnde seja maior do que ateOnde.
	 */
	public Lista<V> recortar(K deOnde, K ateOnde) {

		iniciarMedicao();
		try {
			if (comparar(deOnde, ateOnde) > 0) {
				throw new IllegalArgumentException("O início do intervalo não pode ser maior do que o fim.");
			}
			Lista<V> itens = new Lista<>();
			recortar(raiz, deOnde, ateOnde, itens);
			return itens;
		} finally {
			finalizarMedicao();
		}
	}

	/**
	 * Percurso em ordem restrito ao intervalo: só desce para a esquerda se ainda pode
	 * haver chaves maiores ou iguais a deOnde, e só desce para a direita se ainda pode
	 * haver chaves menores ou iguais a ateOnde.
	 */
	private void recortar(No<K, V> raizArvore, K deOnde, K ateOnde, Lista<V> itens) {

		if (raizArvore == null) {
			return;
		}
		int comparacaoInicio = comparar(deOnde, raizArvore.getChave());
		int comparacaoFim = comparar(ateOnde, raizArvore.getChave());

		if (comparacaoInicio < 0) {          // deOnde < chave: pode haver itens à esquerda
			recortar(raizArvore.getEsquerda(), deOnde, ateOnde, itens);
		}
		if (comparacaoInicio <= 0 && comparacaoFim >= 0) { // deOnde <= chave <= ateOnde
			itens.inserirFinal(raizArvore.getItem());
		}
		if (comparacaoFim > 0) {             // ateOnde > chave: pode haver itens à direita
			recortar(raizArvore.getDireita(), deOnde, ateOnde, itens);
		}
	}

	/**
	 * Retorna o item de menor chave maior ou igual à chave informada (função teto),
	 * percorrendo um único caminho a partir da raiz.
	 *
	 * @param chave chave de referência.
	 * @return o item de menor chave maior ou igual a chave.
	 * @throws java.util.NoSuchElementException caso todas as chaves da árvore sejam
	 *                                          menores do que chave.
	 */
	public V teto(K chave) {

		iniciarMedicao();
		try {
			No<K, V> atual = raiz;
			No<K, V> candidato = null;
			while (atual != null) {
				int comparacao = comparar(chave, atual.getChave());
				if (comparacao == 0) {
					return atual.getItem();
				} else if (comparacao < 0) {
					candidato = atual;           // chave do nó atual é maior: é um candidato a teto
					atual = atual.getEsquerda(); // procura um candidato ainda menor
				} else {
					atual = atual.getDireita();
				}
			}
			if (candidato == null) {
				throw new NoSuchElementException("Todas as chaves da árvore são menores do que a chave informada.");
			}
			return candidato.getItem();
		} finally {
			finalizarMedicao();
		}
	}

	/**
	 * Verifica o fator de balanceamento da raiz da subárvore e, se for 2 ou -2,
	 * aplica a rotação simples ou dupla adequada. Caso contrário, apenas atualiza a
	 * altura da raiz.
	 *
	 * @param raizArvore raiz da subárvore a ser balanceada.
	 * @return a raiz da subárvore balanceada.
	 */
	private No<K, V> balancear(No<K, V> raizArvore) {

		if (raizArvore == null) {
			return null;
		}
		raizArvore.setAltura();
		int fatorBalanceamento = raizArvore.getFatorBalanceamento();

		if (fatorBalanceamento == 2) {
			if (raizArvore.getEsquerda().getFatorBalanceamento() == -1) {
				raizArvore.setEsquerda(rotacionarEsquerda(raizArvore.getEsquerda())); // rotação dupla
			}
			return rotacionarDireita(raizArvore);
		} else if (fatorBalanceamento == -2) {
			if (raizArvore.getDireita().getFatorBalanceamento() == 1) {
				raizArvore.setDireita(rotacionarDireita(raizArvore.getDireita())); // rotação dupla
			}
			return rotacionarEsquerda(raizArvore);
		}
		return raizArvore;
	}

	/**
	 * Rotação simples à direita em torno do nó p.
	 *
	 * @param p raiz da subárvore desbalanceada à esquerda.
	 * @return a nova raiz da subárvore (o antigo filho à esquerda de p).
	 */
	private No<K, V> rotacionarDireita(No<K, V> p) {

		No<K, V> u = p.getEsquerda();
		p.setEsquerda(u.getDireita());
		u.setDireita(p);

		p.setAltura();
		u.setAltura();
		return u;
	}

	/**
	 * Rotação simples à esquerda em torno do nó p.
	 *
	 * @param p raiz da subárvore desbalanceada à direita.
	 * @return a nova raiz da subárvore (o antigo filho à direita de p).
	 */
	private No<K, V> rotacionarEsquerda(No<K, V> p) {

		No<K, V> z = p.getDireita();
		p.setDireita(z.getEsquerda());
		z.setEsquerda(p);

		p.setAltura();
		z.setAltura();
		return z;
	}
}
