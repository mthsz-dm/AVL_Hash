import java.util.NoSuchElementException;

/**
 * Tabela hash com buckets: cada posição da tabela é um bucket, isto é, um vetor pequeno
 * com espaço para TAMANHO_BUCKET entradas. As chaves que caem na mesma posição ficam juntas
 * no mesmo bucket. Se o bucket encher, o item vai para o bucket seguinte (overflow linear).
 *
 * A remoção é lógica, como na TabelaHashAberto: a entrada é marcada como removida e continua
 * ocupando o espaço, para que a pesquisa não pare antes de chegar aos itens que transbordaram.
 *
 * Opcionalmente, a tabela faz rehash: quando os espaços ocupados passam de 75% do total,
 * ela é recriada com o dobro de buckets.
 */
public class TabelaHashBucket<K, V> implements IMapeamento<K, V> {

	/** Quantidade de entradas que cabem em cada bucket. */
	private static final int TAMANHO_BUCKET = 4;

	/** Quando os espaços ocupados passam de 75% do total, a tabela é redimensionada. */
	private static final double FATOR_CARGA_MAXIMO = 0.75;

	private Entrada<K, V>[][] buckets; /// buckets[posição][espaço dentro do bucket]
	private int capacidade;            /// quantidade de buckets.
	private boolean usarRehash;
	private int ocupados;              /// espaços diferentes de null (itens + entradas removidas).

	// atributos de medição
	private long comparacoes;
	private long inicio;
	private long termino;

	/**
	 * Cria uma tabela sem rehash.
	 * @param capacidade quantidade de buckets.
	 * @throws IllegalArgumentException caso a capacidade seja menor do que 1.
	 */
	public TabelaHashBucket(int capacidade) {
		this(capacidade, false);
	}

	/**
	 * @param capacidade quantidade inicial de buckets.
	 * @param usarRehash true para redimensionar a tabela automaticamente.
	 * @throws IllegalArgumentException caso a capacidade seja menor do que 1.
	 */
	public TabelaHashBucket(int capacidade, boolean usarRehash) {

		if (capacidade < 1) {
			throw new IllegalArgumentException("A capacidade da tabela hash não pode ser menor do que 1.");
		}
		this.usarRehash = usarRehash;
		criarBuckets(capacidade);
	}

	/** Cria capacidade buckets vazios (todos os espaços com null). */
	@SuppressWarnings("unchecked")
	private void criarBuckets(int capacidade) {
		this.capacidade = capacidade;
		this.buckets = (Entrada<K, V>[][]) new Entrada[capacidade][TAMANHO_BUCKET];
		this.ocupados = 0;
	}

	/** @return o bucket a ser examinado na tentativa informada (0 = bucket de origem da chave). */
	private int funcaoHash(K chave, int tentativa) {
		return (Math.floorMod(chave.hashCode(), capacidade) + tentativa) % capacidade;
	}

	//#region Medição
	private void iniciarMedicao() {
		comparacoes = 0;
		inicio = System.nanoTime();
	}

	private void finalizarMedicao() {
		termino = System.nanoTime();
	}

	@Override
	public long getComparacoes() {
		return comparacoes;
	}

	@Override
	public double getTempo() {
		return (termino - inicio) / 1_000_000.0;
	}

	/** Compara a chave procurada com a chave de uma entrada armazenada, contabilizando uma comparação. */
	private boolean chavesIguais(K chave, Entrada<K, V> entrada) {
		comparacoes++;
		return chave.equals(entrada.getChave());
	}
	//#endregion

	/**
	 * Insere o item no primeiro espaço livre (vazio ou com entrada removida), começando pelo
	 * bucket de origem da chave. Antes, confere se a chave já existe: a busca percorre os
	 * buckets até achar um espaço vazio (null), pois depois dele a chave não pode estar.
	 * @return a posição (índice do bucket) em que o item foi armazenado.
	 * @throws IllegalArgumentException caso a chave já esteja na tabela.
	 * @throws IllegalStateException caso a tabela esteja cheia (só sem rehash).
	 */
	@Override
	public int inserir(K chave, V item) {

		iniciarMedicao();
		try {
			if (usarRehash && ocupados + 1 > FATOR_CARGA_MAXIMO * capacidade * TAMANHO_BUCKET) {
				rehash();
			}
			int bucketLivre = -1;
			int espacoLivre = -1;
			boolean achouVazio = false;

			for (int tentativa = 0; tentativa < capacidade && !achouVazio; tentativa++) {
				int posicao = funcaoHash(chave, tentativa);
				for (int espaco = 0; espaco < TAMANHO_BUCKET && !achouVazio; espaco++) {
					Entrada<K, V> entrada = buckets[posicao][espaco];
					if (entrada == null || entrada.isRemovida()) {
						if (bucketLivre == -1) { // guarda o primeiro espaço livre
							bucketLivre = posicao;
							espacoLivre = espaco;
						}
						achouVazio = (entrada == null);
					} else if (chavesIguais(chave, entrada)) {
						throw new IllegalArgumentException("Já existe um item com essa chave na tabela.");
					}
				}
			}
			if (bucketLivre == -1) {
				throw new IllegalStateException("A tabela hash está cheia.");
			}
			if (buckets[bucketLivre][espacoLivre] == null) {
				ocupados++;
			}
			buckets[bucketLivre][espacoLivre] = new Entrada<>(chave, item);
			return bucketLivre;
		} finally {
			finalizarMedicao();
		}
	}

	/**
	 * Procura a entrada (não removida) com a chave, a partir do bucket de origem.
	 * Para ao encontrar a chave ou um espaço vazio (null).
	 * @throws NoSuchElementException caso a chave não seja encontrada.
	 */
	private Entrada<K, V> localizar(K chave) {

		for (int tentativa = 0; tentativa < capacidade; tentativa++) {
			int posicao = funcaoHash(chave, tentativa);
			for (int espaco = 0; espaco < TAMANHO_BUCKET; espaco++) {
				Entrada<K, V> entrada = buckets[posicao][espaco];
				if (entrada == null) {
					throw new NoSuchElementException("O item não foi localizado na tabela hash.");
				}
				if (!entrada.isRemovida() && chavesIguais(chave, entrada)) {
					return entrada;
				}
			}
		}
		throw new NoSuchElementException("O item não foi localizado na tabela hash.");
	}

	@Override
	public V pesquisar(K chave) {

		iniciarMedicao();
		try {
			return localizar(chave).getValor();
		} finally {
			finalizarMedicao();
		}
	}

	@Override
	public V remover(K chave) {

		iniciarMedicao();
		try {
			Entrada<K, V> entrada = localizar(chave);
			entrada.setRemovida(true);
			return entrada.getValor();
		} finally {
			finalizarMedicao();
		}
	}

	/**
	 * Rehash: cria o dobro de buckets (próximo primo) e coloca cada item no primeiro espaço
	 * vazio a partir do seu novo bucket de origem. Entradas removidas são descartadas.
	 * As chaves já são todas diferentes, então não é preciso compará-las.
	 */
	private void rehash() {

		Entrada<K, V>[][] bucketsAntigos = buckets;
		criarBuckets(TabelaHash.proximoPrimo(2 * capacidade));

		for (Entrada<K, V>[] bucket : bucketsAntigos) {
			for (Entrada<K, V> entrada : bucket) {
				if (entrada != null && !entrada.isRemovida()) {
					colocarNoPrimeiroVazio(entrada);
				}
			}
		}
	}

	private void colocarNoPrimeiroVazio(Entrada<K, V> entrada) {

		for (int tentativa = 0; tentativa < capacidade; tentativa++) {
			int posicao = funcaoHash(entrada.getChave(), tentativa);
			for (int espaco = 0; espaco < TAMANHO_BUCKET; espaco++) {
				if (buckets[posicao][espaco] == null) {
					buckets[posicao][espaco] = entrada;
					ocupados++;
					return;
				}
			}
		}
	}

	/** @return a quantidade atual de buckets (muda quando há rehash). */
	public int getCapacidade() {
		return capacidade;
	}

	@Override
	public int tamanho() {
		int tamanho = 0;
		for (Entrada<K, V>[] bucket : buckets) {
			for (Entrada<K, V> entrada : bucket) {
				if (entrada != null && !entrada.isRemovida()) {
					tamanho++;
				}
			}
		}
		return tamanho;
	}

	@Override
	public String percorrer() {

		StringBuilder conteudo = new StringBuilder();
		conteudo.append("Tabela com ").append(capacidade).append(" buckets de ").append(TAMANHO_BUCKET)
				.append(" espaços e ").append(tamanho()).append(" itens\n");
		for (int i = 0; i < capacidade; i++) {
			conteudo.append("Bucket[").append(i).append("]:");
			boolean vazio = true;
			for (Entrada<K, V> entrada : buckets[i]) {
				if (entrada != null && !entrada.isRemovida()) {
					conteudo.append(" ").append(entrada.getValor());
					vazio = false;
				}
			}
			conteudo.append(vazio ? " vazio\n" : "\n");
		}
		return conteudo.toString();
	}

	@Override
	public String toString() {
		return percorrer();
	}
}
